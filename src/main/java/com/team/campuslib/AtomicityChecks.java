package com.team.campuslib;

import com.team.campuslib.dto.NewMemberRequest;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.MemberRegistrationService;
import com.team.campuslib.util.SeedDataInitializer;

public final class AtomicityChecks {

    private static int failed = 0;

    private static void check(String name, boolean ok) {
        System.out.println("CHECK " + (ok ? "PASS" : "FAIL") + " - " + name);
        if (!ok) {
            failed++;
        }
    }

    public static void main(String[] args) {
        SeedDataInitializer.seedIfEmpty();
        new AuthService().login("admin", "admin123");
        MemberRegistrationService reg = new MemberRegistrationService();
        String tag = String.valueOf(System.nanoTime() % 100000000L);
        String uname = "atom" + tag;
        int before = reg.listMembers().size();

        MemberRegistrationService.afterMemberInsertHook = () -> {
            throw new IllegalStateException("simulated failure after member insert");
        };
        String error = null;
        try {
            reg.registerMember(new NewMemberRequest("Atom Person",
                    "atom" + tag + "@example.com", null, uname, "password123"));
        } catch (RuntimeException e) {
            error = e.getMessage();
        } finally {
            MemberRegistrationService.afterMemberInsertHook = null;
        }
        check("failure after the member insert is reported", error != null);
        check("no member row was saved", reg.listMembers().size() == before);
        check("no login was saved",
                reg.listMembers().stream().noneMatch(r -> uname.equals(r.username())));

        reg.registerMember(new NewMemberRequest("Atom Person",
                "atom" + tag + "@example.com", null, uname, "password123"));
        check("same email and username register fine afterwards",
                reg.listMembers().size() == before + 1);

        System.exit(failed == 0 ? 0 : 1);
    }
}
