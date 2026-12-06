package com.team.campuslib;

import com.team.campuslib.dto.NewMemberRequest;
import com.team.campuslib.model.Role;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.MemberRegistrationService;
import com.team.campuslib.service.MemberService;
import com.team.campuslib.util.SeedDataInitializer;

public class PermissionChecks {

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

    private static void denied(String label, Runnable action) {
        String m = message(action);
        check(label + " is refused for a student",
                m != null && m.contains("Access denied"));
    }

    private static void refused(String label, Runnable action) {
        check(label + " is refused when signed out", message(action) != null);
    }

    public static void main(String[] args) {
        SeedDataInitializer.seedIfEmpty();

        AuthService auth = new AuthService();
        MemberService members = new MemberService();
        MemberRegistrationService registration = new MemberRegistrationService();
        String tag = String.valueOf(System.nanoTime());

        Runnable register = () -> registration.registerMember(new NewMemberRequest(
                "Perm Test", "perm" + tag + "@campuslib.test", "0000000000",
                "pm" + tag, "password123"));
        Runnable list = registration::listMembers;
        Runnable deactivate = () -> members.deactivateMember(1L);
        Runnable activate = () -> members.activateMember(1L);
        Runnable delete = () -> members.deleteMember(1L);
        Runnable all = members::getAllMembers;
        Runnable createAdmin = () -> auth.createUser("pa" + tag, "password123", Role.ADMIN, null);
        Runnable registerStudent = () -> auth.registerStudent("ps" + tag, "password123", 1L);

        auth.login("student", "student123");
        denied("registerMember", register);
        denied("listMembers", list);
        denied("deactivateMember", deactivate);
        denied("activateMember", activate);
        denied("deleteMember", delete);
        denied("getAllMembers", all);
        denied("createUser", createAdmin);
        denied("registerStudent", registerStudent);
        auth.logout();

        refused("registerMember", register);
        refused("listMembers", list);
        refused("deactivateMember", deactivate);
        refused("deleteMember", delete);
        refused("createUser", createAdmin);

        auth.login("admin", "admin123");
        check("admin can list members", message(list) == null);
        auth.logout();

        System.out.println("ALL PERMISSION CHECKS PASSED");
    }
}
