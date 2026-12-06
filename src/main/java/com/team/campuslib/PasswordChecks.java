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

public class PasswordChecks {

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

    private static Long memberIdByEmail(MemberService members, String email) {
        return members.getAllMembers().stream()
                .filter(m -> email.equals(m.getEmail()))
                .map(Member::getId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("FAIL: member not found " + email));
    }

    public static void main(String[] args) {
        SeedDataInitializer.seedIfEmpty();

        AuthService auth = new AuthService();
        MemberService members = new MemberService();
        MemberRegistrationService registration = new MemberRegistrationService();

        String tag = String.valueOf(System.nanoTime());
        String username = "pw" + tag;
        String password = "password123";
        String email = "pw" + tag + "@campuslib.test";
        String loginlessEmail = "nologin" + tag + "@campuslib.test";

        auth.login("admin", "admin123");
        registration.registerMember(new NewMemberRequest(
                "Password Checks Member", email, "0000000000", username, password));
        Long memberId = memberIdByEmail(members, email);
        members.addMember(new Member("No Login Member", loginlessEmail, "0000000000"));
        Long loginlessId = memberIdByEmail(members, loginlessEmail);
        auth.logout();

        try {
            auth.login(username, password);
            Long userId = load(username).getId();

            check("wrong current password is refused",
                    String.valueOf(message(() -> auth.changePassword(userId, "nope12345", "newpass456")))
                            .contains("incorrect"));
            check("too-short new password is refused",
                    String.valueOf(message(() -> auth.changePassword(userId, password, "short")))
                            .contains("at least"));
            check("same password is refused",
                    message(() -> auth.changePassword(userId, password, password)) != null);
            check("changing someone else's password is refused",
                    String.valueOf(message(() -> auth.changePassword(userId + 99999, password, "newpass456")))
                            .contains("Access denied"));

            auth.changePassword(userId, password, "newpass456");
            auth.logout();
            check("old password no longer works",
                    message(() -> auth.login(username, password)) != null);
            auth.login(username, "newpass456");
            check("new password works", auth.getCurrentUser() != null);
            auth.logout();

            check("signed-out user cannot change a password",
                    message(() -> auth.changePassword(userId, "newpass456", "another789")) != null);

            auth.login(username, "newpass456");
            check("student cannot reset passwords",
                    String.valueOf(message(() -> auth.resetPassword(memberId)))
                            .contains("Access denied"));
            auth.logout();

            auth.login("admin", "admin123");
            String temp = auth.resetPassword(memberId);
            check("reset returns a 12-character temporary password",
                    temp != null && temp.length() == 12);
            check("reset sets the must-change flag", load(username).isMustChangePassword());
            check("reset on a member without a login is refused",
                    String.valueOf(message(() -> auth.resetPassword(loginlessId)))
                            .contains("no login"));
            auth.logout();

            check("previous password stops working after reset",
                    message(() -> auth.login(username, "newpass456")) != null);
            User signedIn = auth.login(username, temp);
            check("temporary password works and login reports must-change",
                    signedIn.isMustChangePassword());

            auth.changePassword(signedIn.getId(), temp, "finalpass789");
            check("changing the password clears the flag in the database",
                    !load(username).isMustChangePassword());
            check("changing the password clears the flag in the session",
                    !auth.getCurrentUser().isMustChangePassword());
            auth.logout();

            auth.login(username, "finalpass789");
            check("final password works", auth.getCurrentUser() != null);
            auth.logout();
        } finally {
            auth.logout();
            auth.login("admin", "admin123");
            members.deleteMember(memberId);
            members.deleteMember(loginlessId);
            auth.logout();
        }

        System.out.println("ALL PASSWORD CHECKS PASSED");
    }
}
