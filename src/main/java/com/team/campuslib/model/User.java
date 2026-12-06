package com.team.campuslib.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Index;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "ux_users_member_id", columnList = "member_id", unique = true)
})
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private boolean active = true;

    private static final DateTimeFormatter TS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    @Column(name = "must_change_password", nullable = false,
            columnDefinition = "integer not null default 0")
    private boolean mustChangePassword = false;

    @Column(name = "failed_attempts", nullable = false,
            columnDefinition = "integer not null default 0")
    private int failedAttempts = 0;

    @Column(name = "locked_until", length = 40)
    private String lockedUntil;

    @Column(name = "last_login_at", length = 40)
    private String lastLoginAt;

    @Column(name = "created_at", length = 40)
    private String createdAt;

    public User() {
    }

    public User(String username, String passwordHash, Role role) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.active = true;
        this.createdAt = LocalDateTime.now().format(TS);
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Column(name = "member_id")
    private Long memberId;

    public Long getMemberId() {
        return memberId;
    }

    public void setMemberId(Long memberId) {
        this.memberId = memberId;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public void setFailedAttempts(int failedAttempts) {
        this.failedAttempts = failedAttempts;
    }

    public LocalDateTime getLockedUntil() {
        return lockedUntil == null ? null : LocalDateTime.parse(lockedUntil);
    }

    public void setLockedUntil(LocalDateTime time) {
        this.lockedUntil = time == null ? null : time.format(TS);
    }

    public boolean isLocked(LocalDateTime now) {
        LocalDateTime until = getLockedUntil();
        return until != null && until.isAfter(now);
    }

    public LocalDateTime getLastLoginAt() {
        return lastLoginAt == null ? null : LocalDateTime.parse(lastLoginAt);
    }

    public void setLastLoginAt(LocalDateTime time) {
        this.lastLoginAt = time == null ? null : time.format(TS);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt == null ? null : LocalDateTime.parse(createdAt);
    }
}
