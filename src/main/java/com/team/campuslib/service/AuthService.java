package com.team.campuslib.service;

import com.team.campuslib.dto.NewMemberRequest;
import com.team.campuslib.exception.ConflictException;
import com.team.campuslib.exception.ValidationException;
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
import java.time.LocalDateTime;
import java.util.Locale;
import com.team.campuslib.model.Member;

import org.mindrot.jbcrypt.BCrypt;

public class AuthService {

    // Compared against when the username is unknown, so response time matches a wrong password.
    private static final String DUMMY_HASH =
            BCrypt.hashpw("dummy-password-for-timing", BCrypt.gensalt());

    public User login(String username, String password) {
        String error = ValidationHelper.validateLogin(username, password);

        if (error != null) {
            throw new IllegalArgumentException(error);
        }

        User user = Transactions.read(em ->
                RepositoryFactory.createUserRepository(em)
                        .findByUsername(username.trim().toLowerCase(Locale.ROOT))
                        .orElse(null));

        LocalDateTime now = LocalDateTime.now();
        String hashToCheck = user == null ? DUMMY_HASH : user.getPasswordHash();
        boolean passwordOk = BCrypt.checkpw(password, hashToCheck);

        if (user != null && user.isLocked(now)) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        if (user == null || !passwordOk) {
            if (user != null) {
                recordFailedLogin(user.getId());
            }
            throw new IllegalArgumentException("Invalid username or password.");
        }

        if (!user.isActive()) {
            throw new IllegalArgumentException(
                    user.getRole() == Role.STUDENT
                            ? inactiveStudentMessage(user)
                            : "Invalid username or password.");
        }

        if (user.getRole() == Role.STUDENT && user.getMemberId() != null) {
            Member member = Transactions.read(em ->
                    RepositoryFactory.createMemberRepository(em)
                            .findById(user.getMemberId())
                            .orElse(null));

            if (member == null || !member.isActive()) {
                throw new IllegalArgumentException(
                        inactiveStudentMessage(user));
            }
        }

        recordSuccessfulLogin(user.getId());
        SessionManager.getInstance().login(user);
        return user;
    }

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final int LOCK_MINUTES = 15;

    private void recordFailedLogin(Long userId) {
        Transactions.write(em -> {
            User u = em.find(User.class, userId);
            if (u != null) {
                int attempts = u.getFailedAttempts() + 1;
                com.team.campuslib.util.AuditLog.record(em, "LOGIN_FAILED", "user", userId, "attempt " + attempts);
                if (attempts >= MAX_FAILED_ATTEMPTS) {
                    u.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
                    com.team.campuslib.util.AuditLog.record(em, "ACCOUNT_LOCKED", "user", userId, "username=" + u.getUsername());
                    u.setFailedAttempts(0);
                } else {
                    u.setFailedAttempts(attempts);
                }
            }
            return null;
        });
    }

    private void recordSuccessfulLogin(Long userId) {
        Transactions.write(em -> {
            User u = em.find(User.class, userId);
            if (u != null) {
                u.setFailedAttempts(0);
                u.setLockedUntil(null);
                u.setLastLoginAt(LocalDateTime.now());
            }
            return null;
        });
    }

    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User current = SessionManager.getInstance().getCurrentUser();
        if (current == null || userId == null || !userId.equals(current.getId())) {
            throw new IllegalStateException(
                    "Access denied: you can only change your own password.");
        }
        if (oldPassword == null || newPassword == null) {
            throw new IllegalArgumentException("Current and new passwords are required.");
        }
        if (newPassword.length() < MemberRegistrationService.MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at least "
                    + MemberRegistrationService.MIN_PASSWORD_LENGTH + " characters.");
        }
        if (newPassword.equals(oldPassword)) {
            throw new IllegalArgumentException(
                    "The new password must be different from the current one.");
        }

        String newHash = BCrypt.hashpw(newPassword, BCrypt.gensalt());

        Transactions.write(em -> {
            User u = em.find(User.class, userId);
            if (u == null || !BCrypt.checkpw(oldPassword, u.getPasswordHash())) {
                throw new IllegalArgumentException("Current password is incorrect.");
            }
            u.setPasswordHash(newHash);
            u.setMustChangePassword(false);
            return null;
        });

        current.setPasswordHash(newHash);
        current.setMustChangePassword(false);
        com.team.campuslib.util.AuditLog.record("PASSWORD_CHANGED", "user", userId, "");
    }

    public String resetPassword(Long memberId) {
        SessionManager.getInstance().requireAdmin();
        if (memberId == null) {
            throw new IllegalArgumentException("Member is required.");
        }

        String temporary = generateTemporaryPassword();
        String hash = BCrypt.hashpw(temporary, BCrypt.gensalt());

        Transactions.write(em -> {
            User u = RepositoryFactory.createUserRepository(em)
                    .findByMemberId(memberId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "This member has no login."));
            u.setPasswordHash(hash);
            u.setMustChangePassword(true);
            u.setFailedAttempts(0);
            u.setLockedUntil(null);
            return null;
        });

        com.team.campuslib.util.AuditLog.record("PASSWORD_RESET", "member", memberId, "");
        return temporary;
    }

    private static String generateTemporaryPassword() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
        java.security.SecureRandom random = new java.security.SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return sb.toString();
    }

    private String inactiveStudentMessage(User user) {
        Long memberId = user.getMemberId();
        Member member = memberId == null ? null : Transactions.read(em ->
                RepositoryFactory.createMemberRepository(em).findById(memberId).orElse(null));
        return member != null && member.isPending()
                ? "Your account is awaiting approval by an administrator."
                : "This member account is deactivated. Please contact an administrator.";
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

        if (password == null || password.length() < MemberRegistrationService.MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at least "
                    + MemberRegistrationService.MIN_PASSWORD_LENGTH + " characters.");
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

        if (password == null || password.length() < MemberRegistrationService.MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at least "
                    + MemberRegistrationService.MIN_PASSWORD_LENGTH + " characters.");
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
        try {
            return new MemberRegistrationService()
                    .signUp(new NewMemberRequest(
                            fullName, email, phone, username, password))
                    .user();
        } catch (ValidationException | ConflictException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }
}
