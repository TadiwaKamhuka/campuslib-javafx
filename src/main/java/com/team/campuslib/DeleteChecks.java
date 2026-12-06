package com.team.campuslib;

import com.team.campuslib.dto.LoanRow;
import com.team.campuslib.dto.NewMemberRequest;
import com.team.campuslib.dto.RegisteredMember;
import com.team.campuslib.model.Member;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.LoanService;
import com.team.campuslib.service.MemberRegistrationService;
import com.team.campuslib.service.MemberService;
import com.team.campuslib.util.SeedDataInitializer;

public final class DeleteChecks {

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

    private static Long loanId(LoanRow row) {
        for (String n : new String[] {"id", "loanId", "getId", "getLoanId"}) {
            try {
                return (Long) row.getClass().getMethod(n).invoke(row);
            } catch (ReflectiveOperationException | ClassCastException ignored) {
            }
        }
        throw new IllegalStateException("No id accessor found on LoanRow");
    }

    private static boolean listed(MemberRegistrationService reg, Long id) {
        return reg.listMembers().stream().anyMatch(r -> r.memberId().equals(id));
    }

    public static void main(String[] args) {
        SeedDataInitializer.seedIfEmpty();
        AuthService auth = new AuthService();
        auth.login("admin", "admin123");
        MemberRegistrationService reg = new MemberRegistrationService();
        MemberService members = new MemberService();
        LoanService loans = new LoanService();

        String tag = String.valueOf(System.nanoTime() % 100000000L);
        String emailA = "dela" + tag + "@example.com";
        RegisteredMember a = reg.registerMember(new NewMemberRequest(
                "Del Alpha", emailA, "0630000001", "dela" + tag, "password123"));
        Long idA = a.member().getId();

        LoanRow loan = loans.borrowBook(1L, idA);
        String blocked = errorOf(() -> members.deleteMember(idA));
        check("delete refused while a loan is open",
                blocked != null && blocked.contains("books on loan"));
        check("refused delete leaves member and login intact",
                listed(reg, idA) && errorOf(() -> {
                    auth.logout();
                    auth.login("dela" + tag, "password123");
                }) == null);
        auth.logout();
        auth.login("admin", "admin123");

        loans.returnBook(loanId(loan));
        members.deleteMember(idA);

        check("member with history disappears from the list", !listed(reg, idA));
        Member kept = members.getMemberById(idA).orElse(null);
        check("row is kept, anonymised, inactive, flagged deleted",
                kept != null && kept.isDeleted() && !kept.isActive()
                        && kept.getFullName().startsWith("Deleted member")
                        && kept.getPhone() == null);
        check("loan history still present",
                loans.getLoansByMember(idA).size() == 1);

        auth.logout();
        String signIn = errorOf(() -> auth.login("dela" + tag, "password123"));
        check("login of deleted member no longer works", signIn != null);
        auth.login("admin", "admin123");

        RegisteredMember again = reg.registerMember(new NewMemberRequest(
                "Del Alpha Again", emailA, null, "dela" + tag, "password123"));
        check("email and username can be reused after delete",
                again.member().getId() != null && !again.member().getId().equals(idA));

        RegisteredMember b = reg.registerMember(new NewMemberRequest(
                "Del Bravo", "delb" + tag + "@example.com", null,
                "delb" + tag, "password123"));
        Long idB = b.member().getId();
        members.deleteMember(idB);
        check("member without history is removed completely",
                members.getMemberById(idB).isEmpty() && !listed(reg, idB));

        RegisteredMember c = reg.registerMember(new NewMemberRequest(
                "Del Charlie", "delc" + tag + "@example.com", null,
                "delc" + tag, "password123"));
        auth.logout();
        auth.login("delc" + tag, "password123");
        check("student cannot delete members",
                errorOf(() -> members.deleteMember(c.member().getId())) != null);
        auth.logout();
        auth.login("admin", "admin123");
        check("refused student delete changed nothing",
                listed(reg, c.member().getId()));

        System.exit(failed == 0 ? 0 : 1);
    }
}
