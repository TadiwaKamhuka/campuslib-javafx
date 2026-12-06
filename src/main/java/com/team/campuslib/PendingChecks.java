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

public class PendingChecks {

    private static final String GENERIC = "Invalid username or password.";

    private static void check(String name, boolean condition) {
        if (!condition) {
            throw new AssertionError("FAIL: " + name);
        }
        System.out.println("PASS: " + name);
    }

    private static String message(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        }
        return null;
    }

    private static User load(String username) {
        return Transactions.read(em -> RepositoryFactory.createUserRepository(em)
                .findByUsername(username).orElseThrow());
    }

    private static Member member(MemberService members, String email) {
        return members.getAllMembers().stream()
                .filter(m -> email.equals(m.getEmail()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("FAIL: member not found"));
    }

    public static void main(String[] args) {
        SeedDataInitializer.seedIfEmpty();

        AuthService auth = new AuthService();
        MemberService members = new MemberService();
        MemberRegistrationService registration = new MemberRegistrationService();

        String tag = String.valueOf(System.nanoTime());
        String username = "sg" + tag;
        String password = "password123";
        String email = "signup" + tag + "@campuslib.test";
        Long memberId = null;

        try {
            registration.signUp(new NewMemberRequest(
                    "Pending Checks Member", email, "0000000000", username, password));

            check("sign-up login starts inactive", !load(username).isActive());

            String right = message(() -> auth.login(username, password));
            check("pending account says awaiting approval with the right password",
                    right != null && right.contains("awaiting approval"));
            check("pending account gives the generic message with a wrong password",
                    GENERIC.equals(message(() -> auth.login(username, "wrongpass123"))));
            check("no session while pending", auth.getCurrentUser() == null);

            auth.login("admin", "admin123");
            Member m = member(members, email);
            memberId = m.getId();
            check("member is inactive and pending", !m.isActive() && m.isPending());
            check("sign-up is audited as anonymous",
                    Transactions.read(em -> ((Number) em.createNativeQuery(
                            "SELECT COUNT(*) FROM audit_log WHERE action = 'SIGN_UP' "
                                    + "AND actor = 'anonymous' AND detail = ?1")
                            .setParameter(1, "username=" + username)
                            .getSingleResult()).longValue()) == 1);

            Long id = memberId;
            members.activateMember(id);
            Member approved = member(members, email);
            check("approved member is active and no longer pending",
                    approved.isActive() && !approved.isPending());
            auth.logout();

            auth.login(username, password);
            check("approved member can sign in", auth.getCurrentUser() != null);
            auth.logout();

            auth.login("admin", "admin123");
            members.deactivateMember(id);
            Member deactivated = member(members, email);
            check("deactivated member is not pending", !deactivated.isActive() && !deactivated.isPending());
            auth.logout();

            String deact = message(() -> auth.login(username, password));
            check("deactivated account says deactivated, not awaiting approval",
                    deact != null && deact.contains("deactivated") && !deact.contains("awaiting"));

            auth.login("admin", "admin123");
            check("signed-in user cannot sign up",
                    message(() -> registration.signUp(new NewMemberRequest(
                            "Other", "other" + tag + "@campuslib.test", "0000000000",
                            "ot" + tag, password))) != null);
            auth.logout();

            auth.login("admin", "admin123");
            members.activateMember(id);
            registration.registerMember(new NewMemberRequest(
                    "Admin Made", "adm" + tag + "@campuslib.test", "0000000000",
                    "ad" + tag, password));
            Member adminMade = member(members, "adm" + tag + "@campuslib.test");
            check("admin-registered members are active immediately",
                    adminMade.isActive() && !adminMade.isPending());
            members.deleteMember(adminMade.getId());
            auth.logout();
        } finally {
            auth.logout();
            if (memberId != null) {
                auth.login("admin", "admin123");
                final Long toDelete = memberId;
                members.deleteMember(toDelete);
                auth.logout();
            }
        }

        System.out.println("ALL PENDING CHECKS PASSED");
    }
}
