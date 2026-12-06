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

import java.time.LocalDateTime;

public class LockoutChecks {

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
            return e.getMessage();
        }
        return null;
    }

    private static User load(String username) {
        return Transactions.read(em -> RepositoryFactory.createUserRepository(em)
                .findByUsername(username).orElseThrow());
    }

    public static void main(String[] args) {
        SeedDataInitializer.seedIfEmpty();

        AuthService auth = new AuthService();
        MemberService members = new MemberService();
        MemberRegistrationService registration = new MemberRegistrationService();

        String tag = String.valueOf(System.nanoTime());
        String username = "lk" + tag;
        String password = "password123";
        String email = "lock" + tag + "@campuslib.test";

        auth.login("admin", "admin123");
        registration.registerMember(new NewMemberRequest(
                "Lockout Checks Member", email, "0000000000", username, password));
        Long memberId = members.getAllMembers().stream()
                .filter(m -> email.equals(m.getEmail()))
                .map(Member::getId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("FAIL: test member not found"));
        auth.logout();

        try {
            for (int i = 0; i < AuthService.MAX_FAILED_ATTEMPTS - 1; i++) {
                message(() -> auth.login(username, "wrongpass123"));
            }
            check("4 wrong passwords are counted",
                    load(username).getFailedAttempts() == AuthService.MAX_FAILED_ATTEMPTS - 1);
            check("not locked after 4 failures", !load(username).isLocked(LocalDateTime.now()));

            auth.login(username, password);
            auth.logout();
            User afterSuccess = load(username);
            check("successful login resets the counter", afterSuccess.getFailedAttempts() == 0);
            check("successful login records last login time", afterSuccess.getLastLoginAt() != null);

            for (int i = 0; i < AuthService.MAX_FAILED_ATTEMPTS; i++) {
                message(() -> auth.login(username, "wrongpass123"));
            }
            check("5 wrong passwords lock the account", load(username).isLocked(LocalDateTime.now()));

            String lockedRight = message(() -> auth.login(username, password));
            check("locked account refuses the right password with the generic message",
                    GENERIC.equals(lockedRight));
            check("no session was created while locked", auth.getCurrentUser() == null);

            Transactions.write(em -> {
                User u = em.find(User.class, load(username).getId());
                u.setLockedUntil(LocalDateTime.now().minusMinutes(1));
                return null;
            });
            check("lock has expired", !load(username).isLocked(LocalDateTime.now()));

            auth.login(username, password);
            check("login works after the lock expires",
                    auth.getCurrentUser() != null && load(username).getLockedUntil() == null);
            auth.logout();
        } finally {
            auth.logout();
            auth.login("admin", "admin123");
            members.deleteMember(memberId);
            auth.logout();
        }

        System.out.println("ALL LOCKOUT CHECKS PASSED");
    }
}
