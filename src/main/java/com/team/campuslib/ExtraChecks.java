package com.team.campuslib;

import com.team.campuslib.model.Book;
import com.team.campuslib.model.Member;
import com.team.campuslib.model.Role;
import com.team.campuslib.model.User;
import com.team.campuslib.observer.DataChangeListener;
import com.team.campuslib.observer.DataChangePublisher;
import com.team.campuslib.observer.DataChangeType;
import com.team.campuslib.repository.RepositoryFactory;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.BookService;
import com.team.campuslib.service.MemberService;
import com.team.campuslib.util.DatabaseManager;
import com.team.campuslib.util.SeedDataInitializer;
import com.team.campuslib.util.Transactions;

import java.util.ArrayList;
import java.util.List;

public class ExtraChecks {

    private static void check(String name, boolean condition) {
        if (!condition) {
            throw new AssertionError("FAIL: " + name);
        }
        System.out.println("PASS: " + name);
    }

    private static void expectError(String name, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            System.out.println("PASS: " + name + " -> " + e.getMessage());
            return;
        }
        throw new AssertionError("FAIL: " + name);
    }

    private static String expectError(String name,
                                      Class<? extends RuntimeException> type,
                                      Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            if (!type.isInstance(e)) {
                throw new AssertionError("FAIL: " + name + " threw "
                        + e.getClass().getSimpleName() + ": " + e.getMessage());
            }
            System.out.println("PASS: " + name + " -> " + e.getMessage());
            return e.getMessage();
        }
        throw new AssertionError("FAIL: " + name + " (nothing thrown)");
    }

    private static Member newMember(MemberService members, String tag, String label) {
        Member m = new Member(
                "Test " + label,
                label + tag + "@campuslib.test",
                "0000000000");
        members.addMember(m);
        return m;
    }

    private static boolean userExists(String username) {
        return Transactions.read(em -> RepositoryFactory.createUserRepository(em)
                .findByUsername(username).isPresent());
    }

    private static boolean memberHasUser(Long memberId) {
        return Transactions.read(em -> RepositoryFactory.createUserRepository(em)
                .existsByMemberId(memberId));
    }

    private static boolean memberEmailExists(String email) {
        return Transactions.read(em -> em.createQuery(
                        "SELECT COUNT(m) FROM Member m WHERE m.email = :e", Long.class)
                .setParameter("e", email)
                .getSingleResult() > 0);
    }

    public static void main(String[] args) {
        SeedDataInitializer.seedIfEmpty();

        AuthService auth = new AuthService();
        BookService books = new BookService();
        String tag = String.valueOf(System.nanoTime());
        String username = "stu" + tag;
        String adminUsername = "adm" + tag;
        String studentUsername = "newstu" + tag;
        String signupUsername = "signup" + tag;
        String xPrefix = "x" + tag;     // all new test usernames start with this

        List<DataChangeType> events = new ArrayList<>();

        MemberService members = new MemberService();
        Member testMember = new Member(
                "Extra Checks Member",
                "extra" + tag + "@campuslib.test",
                "0000000000");
        Member studentMember = new Member(
                "Extra Checks Student Member",
                "studentmember" + tag + "@campuslib.test",
                "0000000000");

        auth.login("admin", "admin123");
        members.addMember(testMember);
        DataChangeListener listener = events::add;

        try {
            auth.login("admin", "admin123");
            DataChangePublisher.getInstance().subscribe(listener);

            Book book = new Book("Observer Check " + tag, "Tester", null, null, 1);
            books.addBook(book);
            check("BOOKS event published after addBook",
                    events.contains(DataChangeType.BOOKS));

            DataChangePublisher.getInstance().unsubscribe(listener);
            events.clear();
            books.deleteBook(book.getId());
            check("no event after unsubscribe", events.isEmpty());

            auth.registerStudent(username, "secret123", testMember.getId());
            auth.logout();
            check("registered student can log in",
                    auth.login(username, "secret123").getRole() == Role.STUDENT);
            check("student account is linked to the correct member",
                    testMember.getId().equals(auth.getCurrentUser().getMemberId()));

            // validation checks run as admin so they fail for the right reason
            auth.login("admin", "admin123");
            expectError("null member ID rejected", IllegalArgumentException.class,
                    () -> auth.registerStudent("nullmember" + tag, "secret123", null));
            check("no account created for null member ID",
                    !userExists("nullmember" + tag));
            expectError("duplicate username rejected",
                    () -> auth.registerStudent(username, "secret123", testMember.getId()));
            expectError("short password rejected",
                    () -> auth.registerStudent("another" + tag, "123", testMember.getId()));

            User createdAdmin = auth.createUser(
                    adminUsername, "adminpass", Role.ADMIN, null);
            check("admin user created",
                    createdAdmin.getRole() == Role.ADMIN);
            members.addMember(studentMember);

            User createdStudent = auth.createUser(
                    studentUsername, "studentpass", Role.STUDENT,
                    studentMember.getId());
            check("student user created",
                    createdStudent.getRole() == Role.STUDENT);

            expectError("admin cannot be linked to a member",
                    () -> auth.createUser(
                            "badadmin" + tag, "adminpass", Role.ADMIN,
                            studentMember.getId()));

            auth.logout();
            User signedUpStudent = auth.signUp(
                    "Signup Member " + tag,
                    "signup" + tag + "@campuslib.test",
                    "0000000000",
                    signupUsername,
                    "secret123");
            check("public signup creates student account",
                    signedUpStudent.getRole() == Role.STUDENT);
            auth.login("admin", "admin123");

            // ---- PR #15 regression: member validation ----
            final Long missingId = 999_999_999L;
            check("precondition: member " + missingId + " does not exist",
                    members.getMemberById(missingId).isEmpty());
            expectError("nonexistent member rejected", IllegalArgumentException.class,
                    () -> auth.registerStudent(xPrefix + "m", "secret123", missingId));
            check("no account created for nonexistent member",
                    !userExists(xPrefix + "m"));

            final Long inactiveId = newMember(members, tag, "inactive").getId();
            members.deactivateMember(inactiveId);
            expectError("inactive member rejected", IllegalArgumentException.class,
                    () -> auth.registerStudent(xPrefix + "i", "secret123", inactiveId));
            check("no account created for inactive member",
                    !userExists(xPrefix + "i") && !memberHasUser(inactiveId));

            final Long dupId = newMember(members, tag, "dup").getId();
            auth.registerStudent(xPrefix + "d1", "secret123", dupId);
            expectError("second account for same member rejected",
                    IllegalArgumentException.class,
                    () -> auth.registerStudent(xPrefix + "d2", "secret123", dupId));
            check("second account not created", !userExists(xPrefix + "d2"));
            check("original account still exists", userExists(xPrefix + "d1"));

            final Long linkedId = newMember(members, tag, "linked").getId();
            auth.registerStudent(xPrefix + "l", "secret123", linkedId);
            String msg = "";
            members.deleteMember(linkedId);
            check("linked member deleted together with its login",
                    members.getMemberById(linkedId).isEmpty()
                            && !userExists(xPrefix + "l"));

            final Long freeId = newMember(members, tag, "free").getId();
            members.deleteMember(freeId);
            check("unlinked member deleted successfully",
                    members.getMemberById(freeId).isEmpty());

            // ---- PR #16: usernames and signup ----
            final Long caseId = newMember(members, tag, "case").getId();
            expectError("username is case-insensitive (duplicate rejected)",
                    () -> auth.createUser(username.toUpperCase(), "secret123",
                            Role.STUDENT, caseId));
            check("no member link created for case-variant username",
                    !memberHasUser(caseId));

            final String rbEmail = "rollback" + tag + "@campuslib.test";
            expectError("signup with taken username rejected",
                    () -> auth.signUp("Rollback " + tag, rbEmail, "0000000000",
                            signupUsername, "secret123"));
            check("failed signup left no orphan member", !memberEmailExists(rbEmail));

            expectError("signup with duplicate email rejected",
                    () -> auth.signUp("Dup Email " + tag,
                            "signup" + tag + "@campuslib.test", "0000000000",
                            xPrefix + "e", "secret123"));
            check("no account created for duplicate email", !userExists(xPrefix + "e"));

            expectError("signup with short password rejected",
                    () -> auth.signUp("Short Pw " + tag,
                            "shortpw" + tag + "@campuslib.test", "0000000000",
                            xPrefix + "p", "123"));
            check("no member created for short password",
                    !memberEmailExists("shortpw" + tag + "@campuslib.test"));

            auth.login("admin", "admin123");
            members.activateMember(signedUpStudent.getMemberId());
            auth.logout();
            check("signed-up student can log in",
                    auth.login(signupUsername, "secret123").getRole() == Role.STUDENT);

            // ---- role restrictions ----
            auth.login("admin", "admin123");
            final Long roleId = newMember(members, tag, "role").getId();

            auth.logout();
            expectError("logged-out user cannot create a user",
                    () -> auth.createUser(xPrefix + "o", "secret123", Role.STUDENT, roleId));
            check("no account created by logged-out user", !userExists(xPrefix + "o"));

            auth.login(username, "secret123");   // student session
            expectError("student cannot create an admin",
                    () -> auth.createUser(xPrefix + "a", "secret123", Role.ADMIN, null));
            check("no admin created by student", !userExists(xPrefix + "a"));
            expectError("student cannot create a student",
                    () -> auth.createUser(xPrefix + "s", "secret123", Role.STUDENT, roleId));
            check("no student created by student", !userExists(xPrefix + "s"));
            expectError("student cannot register a student",
                    () -> auth.registerStudent(xPrefix + "r", "secret123", roleId));
            check("no account registered by student", !userExists(xPrefix + "r"));

            auth.logout();
            check("logout clears the session", auth.getCurrentUser() == null);

            System.out.println("\nALL EXTRA CHECKS PASSED!");

        } finally {
            DataChangePublisher.getInstance().unsubscribe(listener);
            // users first, then members; only rows created by this run
            Transactions.write(em -> {
                em.createQuery("DELETE FROM User u WHERE u.username IN :names")
                        .setParameter("names", List.of(
                                username, adminUsername, studentUsername,
                                signupUsername))
                        .executeUpdate();
                em.createQuery("DELETE FROM User u WHERE u.username LIKE :p")
                        .setParameter("p", xPrefix + "%")
                        .executeUpdate();
                return null;
            });
            Transactions.write(em -> {
                em.createQuery("DELETE FROM Member m WHERE m.email LIKE :e")
                        .setParameter("e", "%" + tag + "@campuslib.test")
                        .executeUpdate();
                return null;
            });
            DatabaseManager.getInstance().shutdown();
        }
    }
}