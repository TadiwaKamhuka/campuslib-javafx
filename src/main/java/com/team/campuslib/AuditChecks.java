package com.team.campuslib;

import com.team.campuslib.dto.NewMemberRequest;
import com.team.campuslib.model.Member;
import com.team.campuslib.model.User;
import com.team.campuslib.repository.RepositoryFactory;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.MemberRegistrationService;
import com.team.campuslib.service.MemberService;
import com.team.campuslib.util.SeedDataInitializer;
import com.team.campuslib.util.Transactions;

public class AuditChecks {

    private static long startId;

    private static void check(String name, boolean condition) {
        if (!condition) {
            throw new AssertionError("FAIL: " + name);
        }
        System.out.println("PASS: " + name);
    }

    private static void ignore(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            // expected for wrong-password attempts
        }
    }

    private static long count(String sql, Object... params) {
        return Transactions.read(em -> {
            var q = em.createNativeQuery(sql);
            for (int i = 0; i < params.length; i++) {
                q.setParameter(i + 1, params[i]);
            }
            return ((Number) q.getSingleResult()).longValue();
        });
    }

    private static long byTarget(String action, Object targetId) {
        return count("SELECT COUNT(*) FROM audit_log WHERE action = ?1 AND target_id = ?2 AND id > ?3",
                action, String.valueOf(targetId), startId);
    }

    private static User load(String username) {
        return Transactions.read(em -> RepositoryFactory.createUserRepository(em)
                .findByUsername(username).orElseThrow());
    }

    public static void main(String[] args) {
        SeedDataInitializer.seedIfEmpty();
        startId = count("SELECT COALESCE(MAX(id), 0) FROM audit_log");

        AuthService auth = new AuthService();
        MemberService members = new MemberService();
        MemberRegistrationService registration = new MemberRegistrationService();

        String tag = String.valueOf(System.nanoTime());
        String username = "au" + tag;
        String password = "password123";
        String email = "audit" + tag + "@campuslib.test";

        auth.login("admin", "admin123");
        registration.registerMember(new NewMemberRequest(
                "Audit Checks Member", email, "0000000000", username, password));
        Long memberId = members.getAllMembers().stream()
                .filter(m -> email.equals(m.getEmail()))
                .map(Member::getId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("FAIL: member not found"));
        Long userId = load(username).getId();
        boolean deleted = false;

        try {
            check("registration is logged",
                    count("SELECT COUNT(*) FROM audit_log WHERE action = 'MEMBER_REGISTERED' "
                            + "AND detail = ?1", "username=" + username) == 1);
            check("registration records the acting admin",
                    count("SELECT COUNT(*) FROM audit_log WHERE action = 'MEMBER_REGISTERED' "
                            + "AND detail = ?1 AND actor = 'admin'", "username=" + username) == 1);

            members.deactivateMember(memberId);
            members.activateMember(memberId);
            check("deactivate is logged", byTarget("MEMBER_DEACTIVATED", memberId) == 1);
            check("activate is logged", byTarget("MEMBER_ACTIVATED", memberId) == 1);
            auth.logout();

            for (int i = 0; i < AuthService.MAX_FAILED_ATTEMPTS; i++) {
                ignore(() -> auth.login(username, "wrongpass123"));
            }
            check("each failed login is logged",
                    byTarget("LOGIN_FAILED", userId) == AuthService.MAX_FAILED_ATTEMPTS);
            check("lockout is logged", byTarget("ACCOUNT_LOCKED", userId) == 1);

            auth.login("admin", "admin123");
            String temp = auth.resetPassword(memberId);
            check("password reset is logged", byTarget("PASSWORD_RESET", memberId) == 1);
            auth.logout();

            auth.login(username, temp);
            auth.changePassword(userId, temp, "finalpass789");
            check("password change is logged", byTarget("PASSWORD_CHANGED", userId) == 1);
            auth.logout();

            check("no password text is stored in the log",
                    count("SELECT COUNT(*) FROM audit_log WHERE detail LIKE ?1 "
                            + "OR detail LIKE ?2 OR detail LIKE ?3",
                            "%" + temp + "%", "%" + password + "%", "%finalpass789%") == 0);

            auth.login("admin", "admin123");
            members.deleteMember(memberId);
            deleted = true;
            check("delete is logged", byTarget("MEMBER_DELETED", memberId) == 1);
            auth.logout();

            ignore(() -> members.deleteMember(memberId));
            check("a refused action writes no log entry",
                    byTarget("MEMBER_DELETED", memberId) == 1);
        } finally {
            auth.logout();
            if (!deleted) {
                auth.login("admin", "admin123");
                members.deleteMember(memberId);
                auth.logout();
            }
        }

        System.out.println("ALL AUDIT CHECKS PASSED");
    }
}
