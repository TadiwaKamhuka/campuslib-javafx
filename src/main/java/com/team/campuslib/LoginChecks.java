package com.team.campuslib;

import com.team.campuslib.dto.NewMemberRequest;
import com.team.campuslib.model.Member;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.MemberRegistrationService;
import com.team.campuslib.service.MemberService;
import com.team.campuslib.util.SeedDataInitializer;

import java.util.Arrays;

public class LoginChecks {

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

    private static long medianNanos(Runnable action) {
        long[] t = new long[5];
        for (int i = 0; i < t.length; i++) {
            long s = System.nanoTime();
            message(action);
            t[i] = System.nanoTime() - s;
        }
        Arrays.sort(t);
        return t[t.length / 2];
    }

    public static void main(String[] args) {
        SeedDataInitializer.seedIfEmpty();

        AuthService auth = new AuthService();
        MemberService members = new MemberService();
        MemberRegistrationService registration = new MemberRegistrationService();

        String tag = String.valueOf(System.nanoTime());
        String username = "lg" + tag;
        String password = "password123";
        String email = "login" + tag + "@campuslib.test";

        auth.login("admin", "admin123");
        registration.registerMember(new NewMemberRequest(
                "Login Checks Member", email, "0000000000", username, password));
        Long memberId = members.getAllMembers().stream()
                .filter(m -> email.equals(m.getEmail()))
                .map(Member::getId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("FAIL: test member not found"));
        auth.logout();

        try {
            String unknown = message(() -> auth.login("nouser" + tag, "whatever123"));
            String wrongPw = message(() -> auth.login(username, "wrongpass123"));
            check("unknown user gets the generic message", GENERIC.equals(unknown));
            check("wrong password gets the generic message", GENERIC.equals(wrongPw));
            check("both messages are identical", unknown != null && unknown.equals(wrongPw));

            auth.login(username, password);
            check("correct login works",
                    auth.getCurrentUser() != null
                            && username.equals(auth.getCurrentUser().getUsername()));
            auth.logout();

            auth.login("admin", "admin123");
            members.deactivateMember(memberId);
            auth.logout();

            String deactivatedWrong = message(() -> auth.login(username, "wrongpass123"));
            check("deactivated + wrong password gives the generic message",
                    GENERIC.equals(deactivatedWrong));
            String deactivatedRight = message(() -> auth.login(username, password));
            check("deactivated + right password says deactivated",
                    deactivatedRight != null && deactivatedRight.contains("deactivated"));

            auth.login("admin", "admin123");
            members.activateMember(memberId);
            auth.logout();
            auth.login(username, password);
            check("reactivated member can sign in again", auth.getCurrentUser() != null);
            auth.logout();

            long tUnknown = medianNanos(() -> auth.login("nouser" + tag, "whatever123"));
            long tWrong = medianNanos(() -> auth.login(username, "wrongpass123"));
            System.out.println("INFO: unknown user " + tUnknown / 1_000_000
                    + " ms, wrong password " + tWrong / 1_000_000 + " ms");
            check("unknown-user path does a real hash (not much faster than wrong password)",
                    tUnknown * 2 >= tWrong);
        } finally {
            auth.logout();
            auth.login("admin", "admin123");
            members.deleteMember(memberId);
            auth.logout();
        }

        System.out.println("ALL LOGIN CHECKS PASSED");
    }
}
