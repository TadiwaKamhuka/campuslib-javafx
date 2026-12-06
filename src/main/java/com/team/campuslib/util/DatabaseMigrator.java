package com.team.campuslib.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.Session;

import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;

final class DatabaseMigrator {

    @FunctionalInterface
    interface Step {
        void apply(java.sql.Connection connection) throws SQLException;
    }

    private record Migration(int version, String description, Step step) {
    }

    private static Step sql(String... statements) {
        return connection -> {
            try (Statement st = connection.createStatement()) {
                for (String s : statements) {
                    st.execute(s);
                }
            }
        };
    }

    private static final List<Migration> MIGRATIONS = List.of(
            new Migration(1, "case-insensitive unique email and username", sql(
                    "CREATE UNIQUE INDEX IF NOT EXISTS ux_members_email_ci "
                            + "ON members(email COLLATE NOCASE)",
                    "CREATE UNIQUE INDEX IF NOT EXISTS ux_users_username_ci "
                            + "ON users(username COLLATE NOCASE)")));

    private DatabaseMigrator() {
    }

    static void run(EntityManagerFactory emf) {
        EntityManager em = emf.createEntityManager();
        try {
            var tx = em.getTransaction();
            tx.begin();
            em.createNativeQuery(
                    "CREATE TABLE IF NOT EXISTS schema_version ("
                            + "version integer primary key, "
                            + "description varchar(255) not null, "
                            + "applied_at varchar(40) not null)").executeUpdate();
            tx.commit();

            int current = ((Number) em.createNativeQuery(
                    "SELECT COALESCE(MAX(version), 0) FROM schema_version")
                    .getSingleResult()).intValue();

            for (Migration m : MIGRATIONS) {
                if (m.version() <= current) {
                    continue;
                }
                tx = em.getTransaction();
                try {
                    tx.begin();
                    em.unwrap(Session.class).doWork(m.step()::apply);
                    em.createNativeQuery(
                            "INSERT INTO schema_version(version, description, applied_at) "
                                    + "VALUES (?1, ?2, ?3)")
                            .setParameter(1, m.version())
                            .setParameter(2, m.description())
                            .setParameter(3, LocalDateTime.now().toString())
                            .executeUpdate();
                    tx.commit();
                } catch (RuntimeException e) {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                    throw new IllegalStateException("Database migration "
                            + m.version() + " (" + m.description() + ") failed: "
                            + e.getMessage(), e);
                }
            }
        } finally {
            em.close();
        }
    }
}
