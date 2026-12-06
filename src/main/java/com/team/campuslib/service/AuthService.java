package com.team.campuslib.service;

import com.team.campuslib.model.Role;
import com.team.campuslib.model.User;
import com.team.campuslib.repository.RepositoryFactory;
import com.team.campuslib.repository.UserRepository;
import com.team.campuslib.repository.MemberRepository;
import com.team.campuslib.util.SessionManager;
import com.team.campuslib.util.Transactions;
import com.team.campuslib.util.ValidationHelper;
import com.team.campuslib.observer.DataChangePublisher;
import com.team.campuslib.observer.DataChangeType;

import java.time.LocalDate;
import java.util.Locale;
import com.team.campuslib.model.Member;

import org.mindrot.jbcrypt.BCrypt;

public class AuthService {

    public User login(String username, String password) {
        String error = ValidationHelper.validateLogin(username, password);

        if (error != null) {
            throw new IllegalArgumentException(error);
        }

        User user = Transactions.read(em ->
                RepositoryFactory.createUserRepository(em)
                        .findByUsername(username.trim().toLowerCase(Locale.ROOT))
                        .orElse(null));

        if (user == null
                || !BCrypt.checkpw(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        if (!user.isActive()) {
            throw new IllegalArgumentException(
                    user.getRole() == Role.STUDENT
                            ? "This member account is deactivated. Please contact an administrator."
                            : "Invalid username or password.");
        }

        if (user.getRole() == Role.STUDENT && user.getMemberId() != null) {
            Member member = Transactions.read(em ->
                    RepositoryFactory.createMemberRepository(em)
                            .findById(user.getMemberId())
                            .orElse(null));

            if (member == null || !member.isActive()) {
                throw new IllegalArgumentException(
                        "This member account is deactivated. Please contact an administrator.");
            }
        }

        SessionManager.getInstance().login(user);
        return user;
    }

    public void logout() {
        SessionManager.getInstance().logout();
    }

    public User getCurrentUser() {
        return SessionManager.getInstance().getCurrentUser();
    }

    public void registerStudent(String username, String password, Long memberId) {
        SessionManager.getInstance().requireAdmin();
        String name = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);

        if (name.length() < 3) {
            throw new IllegalArgumentException(
                    "Username must be at least 3 characters.");
        }

        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException(
                    "Password must be at least 6 characters.");
        }

        if (memberId == null) {
            throw new IllegalArgumentException(
                    "A student account must be linked to a member.");
        }

        String hash = BCrypt.hashpw(password, BCrypt.gensalt());

        Transactions.write(em -> {
            UserRepository users = RepositoryFactory.createUserRepository(em);

            if (users.findByUsername(name).isPresent()) {
                throw new IllegalArgumentException(
                        "This username is already taken.");
            }

            Member member = RepositoryFactory.createMemberRepository(em)
                    .findById(memberId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Member not found with ID: " + memberId));

            if (!member.isActive()) {
                throw new IllegalArgumentException(
                        "Cannot register a student for an inactive member.");
            }

            if (users.existsByMemberId(memberId)) {
                throw new IllegalArgumentException(
                        "This member already has a user account.");
            }

            User user = new User(name, hash, Role.STUDENT);
            user.setMemberId(memberId);
            users.save(user);
            return null;
        });
    }

    public User createUser(String username, String password, Role role, Long memberId) {
        SessionManager.getInstance().requireAdmin();

        String name = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);

        if (name.length() < 3) {
            throw new IllegalArgumentException(
                    "Username must be at least 3 characters.");
        }

        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException(
                    "Password must be at least 6 characters.");
        }

        if (role == null) {
            throw new IllegalArgumentException("Role is required.");
        }

        String hash = BCrypt.hashpw(password, BCrypt.gensalt());

        return Transactions.write(em -> {
            UserRepository users = RepositoryFactory.createUserRepository(em);

            if (users.findByUsername(name).isPresent()) {
                throw new IllegalArgumentException(
                        "This username is already taken.");
            }

            if (role == Role.ADMIN) {
                if (memberId != null) {
                    throw new IllegalArgumentException(
                            "Admin accounts cannot be linked to a member.");
                }

                User admin = new User(name, hash, Role.ADMIN);
                users.save(admin);
                return admin;
            }

            if (role == Role.STUDENT) {
                if (memberId == null) {
                    throw new IllegalArgumentException(
                            "A student account must be linked to a member.");
                }

                Member member = RepositoryFactory.createMemberRepository(em)
                        .findById(memberId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Member not found with ID: " + memberId));

                if (!member.isActive()) {
                    throw new IllegalArgumentException(
                            "Cannot register a student for an inactive member.");
                }

                if (users.existsByMemberId(memberId)) {
                    throw new IllegalArgumentException(
                            "This member already has a user account.");
                }

                User student = new User(name, hash, Role.STUDENT);
                student.setMemberId(memberId);
                users.save(student);
                return student;
            }

            throw new IllegalArgumentException("Unsupported role.");
        });
    }

    public java.util.Set<Long> getMemberIdsWithAccounts() {
        SessionManager.getInstance().requireAdmin();
        return Transactions.read(em ->
                RepositoryFactory.createUserRepository(em)
                        .findMemberIdsWithAccounts());
    }

    public User signUp(
            String fullName,
            String email,
            String phone,
            String username,
            String password
    ) {
        if (SessionManager.getInstance().getCurrentUser() != null) {
            throw new IllegalStateException(
                    "Log out before creating a new account.");
        }

        Member member = new Member(fullName, email, phone);

        if (member.getFullName() != null) {
            member.setFullName(member.getFullName().trim());
        }

        if (member.getEmail() != null) {
            member.setEmail(member.getEmail().trim().toLowerCase(Locale.ROOT));
        }

        if (member.getPhone() != null && member.getPhone().isBlank()) {
            member.setPhone(null);
        } else if (member.getPhone() != null) {
            member.setPhone(member.getPhone().trim());
        }

        String error = ValidationHelper.validateMember(member);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }

        String name = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);

        if (name.length() < 3) {
            throw new IllegalArgumentException(
                    "Username must be at least 3 characters.");
        }

        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException(
                    "Password must be at least 6 characters.");
        }

        String hash = BCrypt.hashpw(password, BCrypt.gensalt());

        User user = Transactions.write(em -> {
            MemberRepository members =
                    RepositoryFactory.createMemberRepository(em);

            if (members.existsByEmail(member.getEmail(), null)) {
                throw new IllegalArgumentException(
                        "A member with this email already exists.");
            }

            member.setRegistrationDate(LocalDate.now());
            member.setActive(true);
            members.save(member);

            UserRepository users =
                    RepositoryFactory.createUserRepository(em);

            if (users.findByUsername(name).isPresent()) {
                throw new IllegalArgumentException(
                        "This username is already taken.");
            }

            User student = new User(name, hash, Role.STUDENT);
            student.setMemberId(member.getId());
            users.save(student);

            return student;
        });

        DataChangePublisher.publish(DataChangeType.MEMBERS);
        return user;
    }
}
