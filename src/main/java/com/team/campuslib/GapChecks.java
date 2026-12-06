package com.team.campuslib;

import com.team.campuslib.dto.LoanRow;
import com.team.campuslib.dto.NewMemberRequest;
import com.team.campuslib.dto.RegisteredMember;
import com.team.campuslib.exception.ConflictException;
import com.team.campuslib.model.Member;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.LoanService;
import com.team.campuslib.service.MemberRegistrationService;
import com.team.campuslib.service.MemberService;
import com.team.campuslib.util.SeedDataInitializer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class GapChecks {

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
            return e.getClass().getSimpleName() + ": " + e.getMessage();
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

    public static void main(String[] args) throws Exception {
        SeedDataInitializer.seedIfEmpty();
        new AuthService().login("admin", "admin123");
        MemberRegistrationService reg = new MemberRegistrationService();
        MemberService members = new MemberService();
        LoanService loans = new LoanService();
        String tag = String.valueOf(System.nanoTime() % 100000000L);

        RegisteredMember e1 = reg.registerMember(new NewMemberRequest(
                "Edit One", "edit1" + tag + "@example.com", null, "edit1" + tag, "password123"));
        RegisteredMember e2 = reg.registerMember(new NewMemberRequest(
                "Edit Two", "edit2" + tag + "@example.com", null, "edit2" + tag, "password123"));
        Long id1 = e1.member().getId();

        Member m = members.getMemberById(id1).orElseThrow();
        m.setFullName("Edited " + tag);
        String sameEmailErr = errorOf(() -> members.updateMember(m));
        check("edit keeps own email without a false conflict", sameEmailErr == null);
        check("edit persisted",
                members.getMemberById(id1).orElseThrow().getFullName().equals("Edited " + tag));

        Member m2 = members.getMemberById(id1).orElseThrow();
        m2.setEmail(e2.member().getEmail());
        String dupErr = errorOf(() -> members.updateMember(m2));
        check("edit to another member's email is rejected", dupErr != null && dupErr.contains("email"));
        check("rejected edit left the original email",
                members.getMemberById(id1).orElseThrow().getEmail().equals(e1.member().getEmail()));

        RegisteredMember d = reg.registerMember(new NewMemberRequest(
                "Loan Holder", "holder" + tag + "@example.com", null, "holder" + tag, "password123"));
        LoanRow loan = loans.borrowBook(1L, d.member().getId());

        String deactErr = errorOf(() -> members.deactivateMember(d.member().getId()));
        check("deactivating a member with an open loan is refused",
                deactErr != null && deactErr.contains("on loan"));
        String retErr = errorOf(() -> loans.returnBook(loanId(loan)));
        check("loan of a member with a refused deactivation can be returned", retErr == null);
        if (retErr != null) {
            System.out.println("  detail: " + retErr);
        }
        String laterErr = errorOf(() -> members.deactivateMember(d.member().getId()));
        check("member can be deactivated once the loan is returned", laterErr == null);

        int ok = 0;
        int conflict = 0;
        List<String> other = new ArrayList<>();
        for (int round = 0; round < 10; round++) {
            final int rd = round;
            final String email = "race" + tag + "_" + rd + "@example.com";
            CountDownLatch go = new CountDownLatch(1);
            ExecutorService ex = Executors.newFixedThreadPool(2);
            List<Future<String>> fs = new ArrayList<>();
            for (int k = 0; k < 2; k++) {
                final int n = k;
                fs.add(ex.submit(() -> {
                    go.await();
                    try {
                        reg.registerMember(new NewMemberRequest("Race " + n, email, null,
                                "race" + tag + "_" + rd + "_" + n, "password123"));
                        return "OK";
                    } catch (ConflictException e) {
                        return "CONFLICT";
                    } catch (Exception e) {
                        return "OTHER " + e.getClass().getSimpleName() + ": " + e.getMessage();
                    }
                }));
            }
            go.countDown();
            for (Future<String> f : fs) {
                String r = f.get();
                if (r.equals("OK")) {
                    ok++;
                } else if (r.equals("CONFLICT")) {
                    conflict++;
                } else {
                    other.add(r);
                }
            }
            ex.shutdown();
        }
        System.out.println("  race totals: ok=" + ok + " conflict=" + conflict + " other=" + other.size());
        other.stream().distinct().limit(3).forEach(s -> System.out.println("  race other: " + s));
        check("race: exactly one winner per round", ok == 10);
        check("race: every loser got a ConflictException", other.isEmpty() && conflict == 10);

        System.exit(failed == 0 ? 0 : 1);
    }
}
