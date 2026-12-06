package com.team.campuslib;

import com.team.campuslib.dto.MemberRow;
import com.team.campuslib.dto.NewMemberRequest;
import com.team.campuslib.dto.RegisteredMember;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.LoanService;
import com.team.campuslib.service.MemberRegistrationService;
import com.team.campuslib.service.MemberService;
import com.team.campuslib.util.SeedDataInitializer;

public final class DeactivationChecks {

    private static int failed = 0;

    private static void check(String name, boolean ok) {
        System.out.println("CHECK " + (ok ? "PASS" : "FAIL") + " - " + name);
        if (!ok) {
            failed++;
        }
    }

    private static String errorOf(Runnable action) {
        try {
            action.run();
            return null;
        } catch (RuntimeException e) {
            return e.getMessage();
        }
    }

    private static MemberRow row(MemberRegistrationService svc, Long id) {
        return svc.listMembers().stream()
                .filter(r -> r.memberId().equals(id))
                .findFirst().orElseThrow();
    }

    public static void main(String[] args) {
        SeedDataInitializer.seedIfEmpty();
        AuthService auth = new AuthService();
        auth.login("admin", "admin123");
        MemberRegistrationService reg = new MemberRegistrationService();
        MemberService members = new MemberService();
        LoanService loans = new LoanService();

        String tag = String.valueOf(System.nanoTime() % 100000000L);
        RegisteredMember r = reg.registerMember(new NewMemberRequest(
                "Deact Person", "deact" + tag + "@example.com", null,
                "deact" + tag, "password123"));
        Long id = r.member().getId();

        members.deactivateMember(id);
        MemberRow off = row(reg, id);
        check("deactivate sets member and login inactive",
                !off.memberActive() && Boolean.FALSE.equals(off.userActive()));

        auth.logout();
        String msg = errorOf(() -> auth.login("deact" + tag, "password123"));
        check("correct password shows the deactivated message",
                msg != null && msg.contains("deactivated"));
        String bad = errorOf(() -> auth.login("deact" + tag, "wrong-password"));
        check("wrong password still shows the generic message",
                "Invalid username or password.".equals(bad));

        auth.login("admin", "admin123");
        String borrow = errorOf(() -> loans.borrowBook(1L, id));
        check("inactive member cannot borrow",
                borrow != null && borrow.contains("Inactive"));

        members.activateMember(id);
        MemberRow on = row(reg, id);
        check("activate sets member and login active",
                on.memberActive() && Boolean.TRUE.equals(on.userActive()));

        auth.logout();
        String again = errorOf(() -> auth.login("deact" + tag, "password123"));
        check("student can sign in again after activation", again == null);

        System.exit(failed == 0 ? 0 : 1);
    }
}
