package com.team.campuslib.util;

import com.team.campuslib.model.User;
import jakarta.persistence.EntityManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class AuditLog {

    private static final DateTimeFormatter TS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private AuditLog() {
    }

    private static String actor() {
        User u = SessionManager.getInstance().getCurrentUser();
        return u == null ? "anonymous" : u.getUsername();
    }

    // Use inside an existing transaction. Never pass passwords in detail.
    public static void record(EntityManager em, String action, String targetType,
                              Object targetId, String detail) {
        em.createNativeQuery("INSERT INTO audit_log "
                        + "(occurred_at, actor, action, target_type, target_id, detail) "
                        + "VALUES (?1, ?2, ?3, ?4, ?5, ?6)")
                .setParameter(1, LocalDateTime.now().format(TS))
                .setParameter(2, actor())
                .setParameter(3, action)
                .setParameter(4, targetType)
                .setParameter(5, targetId == null ? "" : String.valueOf(targetId))
                .setParameter(6, detail == null ? "" : detail)
                .executeUpdate();
    }

    // Use after an action has succeeded. A logging failure never undoes the action.
    public static void record(String action, String targetType, Object targetId, String detail) {
        try {
            Transactions.write(em -> {
                record(em, action, targetType, targetId, detail);
                return null;
            });
        } catch (RuntimeException e) {
            System.err.println("Audit log write failed for " + action + ": " + e.getMessage());
        }
    }
}
