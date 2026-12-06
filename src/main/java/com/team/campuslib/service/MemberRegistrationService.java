package com.team.campuslib.service;

import com.team.campuslib.dto.MemberRow;
import com.team.campuslib.dto.NewMemberRequest;
import com.team.campuslib.dto.RegisteredMember;
import com.team.campuslib.exception.ConflictException;
import com.team.campuslib.exception.ValidationException;
import com.team.campuslib.model.Member;
import com.team.campuslib.model.Role;
import com.team.campuslib.model.User;
import com.team.campuslib.observer.DataChangePublisher;
import com.team.campuslib.observer.DataChangeType;
import com.team.campuslib.repository.MemberRepository;
import com.team.campuslib.repository.RepositoryFactory;
import com.team.campuslib.repository.UserRepository;
import com.team.campuslib.util.SessionManager;
import com.team.campuslib.util.Transactions;
import com.team.campuslib.util.ValidationHelper;

import org.mindrot.jbcrypt.BCrypt;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public class MemberRegistrationService {

    public static final int MIN_USERNAME_LENGTH = 3;

    /** Test-only: runs inside the transaction right after the member insert. */
    public static volatile Runnable afterMemberInsertHook;
    public static final int MIN_PASSWORD_LENGTH = 8;

    public RegisteredMember registerMember(NewMemberRequest req) {
        RegisteredMember result = registerMemberInternal(req);
        com.team.campuslib.util.AuditLog.record("MEMBER_REGISTERED", "member", "", "username=" + req.username());
        return result;
    }

    private RegisteredMember registerMemberInternal(NewMemberRequest req) {
        SessionManager.getInstance().requireAdmin();
        return create(req, true);
    }

    public RegisteredMember signUp(NewMemberRequest req) {
        RegisteredMember result = signUpInternal(req);
        com.team.campuslib.util.AuditLog.record("SIGN_UP", "member", "", "username=" + req.username());
        return result;
    }

    private RegisteredMember signUpInternal(NewMemberRequest req) {
        if (SessionManager.getInstance().getCurrentUser() != null) {
            throw new IllegalStateException(
                    "Log out before creating a new account.");
        }
        return create(req, false);
    }

    private RegisteredMember create(NewMemberRequest req, boolean active) {
        final int maxAttempts = 8;
        for (int attempt = 1; ; attempt++) {
            try {
                return createOnce(req, active);
            } catch (RuntimeException e) {
                if (!isLockError(e)) {
                    throw e;
                }
                if (attempt >= maxAttempts) {
                    throw new ConflictException(
                            "The system is busy. Please try again.");
                }
                try {
                    Thread.sleep(50L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new ConflictException(
                            "The system is busy. Please try again.");
                }
            }
        }
    }

    private static boolean isLockError(Throwable error) {
        Throwable t = error;
        for (int depth = 0; t != null && depth < 10; depth++) {
            String m = t.getMessage();
            if (m != null && (m.contains("SQLITE_BUSY")
                    || m.contains("database is locked")
                    || m.contains("database table is locked"))) {
                return true;
            }
            t = t.getCause();
        }
        return false;
    }

    private RegisteredMember createOnce(NewMemberRequest req, boolean active) {

        if (req == null) {
            throw new ValidationException("Registration data is required.");
        }

        String fullName = req.fullName() == null ? null : req.fullName().trim();
        String email = req.email() == null
                ? null : req.email().trim().toLowerCase(Locale.ROOT);
        String phone = (req.phone() == null || req.phone().isBlank())
                ? null : req.phone().trim();

        Member member = new Member(fullName, email, phone);
        String error = ValidationHelper.validateMember(member);
        if (error != null) {
            throw new ValidationException(error);
        }

        String username = req.username() == null
                ? "" : req.username().trim().toLowerCase(Locale.ROOT);
        if (username.length() < MIN_USERNAME_LENGTH) {
            throw new ValidationException(
                    "Username must be at least " + MIN_USERNAME_LENGTH
                            + " characters.");
        }

        String password = req.password();
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH
                            + " characters.");
        }

        String hash = BCrypt.hashpw(password, BCrypt.gensalt());

        RegisteredMember result;
        try {
            result = Transactions.write(em -> {
                MemberRepository members =
                        RepositoryFactory.createMemberRepository(em);
                UserRepository users =
                        RepositoryFactory.createUserRepository(em);

                if (members.existsByEmail(member.getEmail(), null)) {
                    throw new ConflictException(
                            "A member with this email already exists.");
                }
                if (users.findByUsername(username).isPresent()) {
                    throw new ConflictException(
                            "This username is already taken.");
                }

                member.setRegistrationDate(LocalDate.now());
                member.setActive(active);
                members.save(member);
                Runnable hook = afterMemberInsertHook;
                if (hook != null) {
                    hook.run();
                }

                User user = new User(username, hash, Role.STUDENT);
                user.setMemberId(member.getId());
               user.setActive(active);
                users.save(user);

                return new RegisteredMember(member, user);
            });
        } catch (ConflictException | ValidationException e) {
            throw e;
        } catch (IllegalArgumentException e) {
            throw new ConflictException(e.getMessage());
        }

        DataChangePublisher.publish(DataChangeType.MEMBERS);
        return result;
    }

    public List<MemberRow> listMembers() {
        SessionManager.getInstance().requireAdmin();
        return Transactions.read(em ->
                RepositoryFactory.createMemberRepository(em).findRows());
    }
}
