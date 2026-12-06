package com.team.campuslib;

import com.team.campuslib.dto.MemberRow;
import com.team.campuslib.dto.NewMemberRequest;
import com.team.campuslib.dto.RegisteredMember;
import com.team.campuslib.exception.ConflictException;
import com.team.campuslib.exception.ValidationException;
import com.team.campuslib.model.Role;
import com.team.campuslib.model.User;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.MemberRegistrationService;
import com.team.campuslib.util.SeedDataInitializer;

public final class RegistrationChecks {

    private static int failed = 0;

    private static void check(String name, boolean ok) {
        System.out.println("CHECK " + (ok ? "PASS" : "FAIL") + " - " + name);
        if (!ok) {
            failed++;
        }
    }

    public static void main(String[] args) {
        SeedDataInitializer.seedIfEmpty();
        AuthService auth = new AuthService();
        auth.login("admin", "admin123");
        MemberRegistrationService svc = new MemberRegistrationService();

        String tag = String.valueOf(System.nanoTime() % 100000000L);
        String username = "check" + tag;
        String email = "check" + tag + "@example.com";

        RegisteredMember r = svc.registerMember(new NewMemberRequest(
                "Check Person", email, "0630000009", "Check" + tag, "password123"));
        check("member and login are linked, active, STUDENT",
                r.user().getMemberId().equals(r.member().getId())
                        && r.member().isActive() && r.user().isActive()
                        && r.user().getRole() == Role.STUDENT);
        check("username stored trimmed and lower-case",
                r.user().getUsername().equals(username));

        auth.logout();
        User signedIn = auth.login("CHECK" + tag, "password123");
        check("new student can sign in",
                signedIn.getMemberId().equals(r.member().getId()));
        auth.logout();
        auth.login("admin", "admin123");

        int countBefore = svc.listMembers().size();

        boolean conflict = false;
        try {
            svc.registerMember(new NewMemberRequest(
                    "Other", "other" + tag + "@example.com", null,
                    "CHECK" + tag, "password123"));
        } catch (ConflictException e) {
            conflict = true;
        }
        check("same username in another case is rejected", conflict);
        check("no member row left behind after that failure",
                svc.listMembers().size() == countBefore);

        conflict = false;
        try {
            svc.registerMember(new NewMemberRequest(
                    "Other", email.toUpperCase(), null,
                    "other" + tag, "password123"));
        } catch (ConflictException e) {
            conflict = true;
        }
        check("same email in another case is rejected", conflict);

        boolean invalid = false;
        try {
            svc.registerMember(new NewMemberRequest(
                    "Short Pw", "short" + tag + "@example.com", null,
                    "short" + tag, "abc"));
        } catch (ValidationException e) {
            invalid = true;
        }
        check("password shorter than 8 is rejected", invalid);

        boolean rowOk = false;
        boolean someWithoutLogin = false;
        for (MemberRow row : svc.listMembers()) {
            if (row.memberId().equals(r.member().getId())) {
                rowOk = username.equals(row.username())
                        && Boolean.TRUE.equals(row.userActive())
                        && row.activeLoanCount() == 0;
            }
            if (row.username() == null) {
                someWithoutLogin = true;
            }
        }
        check("listMembers shows username, user flag, loan count", rowOk);
        check("listMembers includes members without a login", someWithoutLogin);

        System.exit(failed == 0 ? 0 : 1);
    }
}
