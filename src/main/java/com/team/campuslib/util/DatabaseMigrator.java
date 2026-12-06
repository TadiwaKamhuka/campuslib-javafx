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

    private static Step addColumns(String table, String... definitions) {
        return connection -> {
            java.util.Set<String> existing = new java.util.HashSet<>();
            try (Statement st = connection.createStatement();
                 java.sql.ResultSet rs = st.executeQuery(
                         "PRAGMA table_info(" + table + ")")) {
                while (rs.next()) {
                    existing.add(rs.getString("name").toLowerCase());
                }
            }
            try (Statement st = connection.createStatement()) {
                for (String def : definitions) {
                    String name = def.substring(0, def.indexOf(' '));
                    if (!existing.contains(name.toLowerCase())) {
                        st.execute("ALTER TABLE " + table + " ADD COLUMN " + def);
                    }
                }
            }
        };
    }

    private static void requireZero(Statement st, String query, String message)
            throws SQLException {
        try (java.sql.ResultSet rs = st.executeQuery(query)) {
            rs.next();
            int n = rs.getInt(1);
            if (n != 0) {
                throw new SQLException(n + " " + message
                        + "; fix the data before migrating.");
            }
        }
    }

    private static void rebuildUsersWithConstraints(java.sql.Connection connection)
            throws SQLException {
        String cols = "id, active, member_id, password_hash, role, username, "
                + "must_change_password, failed_attempts, locked_until, "
                + "last_login_at, created_at";
        try (Statement st = connection.createStatement()) {
            requireZero(st, "SELECT count(*) FROM users WHERE member_id IS NOT NULL "
                    + "AND member_id NOT IN (SELECT id FROM members)",
                    "login(s) point to a member that does not exist");
            requireZero(st, "SELECT count(*) FROM users WHERE role = 'STUDENT' "
                    + "AND member_id IS NULL",
                    "student login(s) have no member");
            st.execute("DROP TABLE IF EXISTS users_new");
            st.execute("CREATE TABLE users_new ("
                    + "id integer, "
                    + "active boolean not null, "
                    + "member_id bigint, "
                    + "password_hash varchar(255) not null, "
                    + "role varchar(255) not null check (role in ('ADMIN','STUDENT')), "
                    + "username varchar(255) not null unique, "
                    + "must_change_password integer not null default 0, "
                    + "failed_attempts integer not null default 0, "
                    + "locked_until varchar(40), "
                    + "last_login_at varchar(40), "
                    + "created_at varchar(40), "
                    + "primary key (id), "
                    + "constraint ck_users_student_member "
                    + "check (role = 'ADMIN' OR member_id IS NOT NULL), "
                    + "constraint fk_users_member foreign key (member_id) "
                    + "references members(id))");
            st.execute("INSERT INTO users_new (" + cols + ") SELECT " + cols
                    + " FROM users");
            st.execute("DROP TABLE users");
            st.execute("ALTER TABLE users_new RENAME TO users");
            st.execute("CREATE UNIQUE INDEX ux_users_member_id ON users(member_id)");
            st.execute("CREATE UNIQUE INDEX ux_users_username_ci "
                    + "ON users(username COLLATE NOCASE)");
        }
    }

    private static final List<Migration> MIGRATIONS = List.of(
            new Migration(1, "case-insensitive unique email and username", sql(
                    "CREATE UNIQUE INDEX IF NOT EXISTS ux_members_email_ci "
                            + "ON members(email COLLATE NOCASE)",
                    "CREATE UNIQUE INDEX IF NOT EXISTS ux_users_username_ci "
                            + "ON users(username COLLATE NOCASE)")),
            new Migration(2, "add security and audit columns", connection -> {
                addColumns("users",
                        "must_change_password integer not null default 0",
                        "failed_attempts integer not null default 0",
                        "locked_until varchar(40)",
                        "last_login_at varchar(40)",
                        "created_at varchar(40)").apply(connection);
                addColumns("members",
                        "deactivated_at varchar(40)",
                        "created_at varchar(40)").apply(connection);
            }),
            new Migration(3, "deactivate legacy members without a login", sql(
                    "UPDATE members SET deleted = 0 WHERE deleted IS NULL",
                    "UPDATE members SET active = 0, "
                            + "deactivated_at = strftime('%Y-%m-%dT%H:%M:%S', 'now') "
                            + "WHERE active = 1 AND deleted = 0 "
                            + "AND id NOT IN (SELECT member_id FROM users "
                            + "WHERE member_id IS NOT NULL)")),
            new Migration(4, "users: student-member check and member foreign key",
                    DatabaseMigrator::rebuildUsersWithConstraints),
           new Migration(5, "audit log table", sql(
                   "CREATE TABLE IF NOT EXISTS audit_log ("
                           + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                           + "occurred_at varchar(40) NOT NULL, "
                           + "actor varchar(100) NOT NULL, "
                           + "action varchar(50) NOT NULL, "
                           + "target_type varchar(30) NOT NULL, "
                           + "target_id varchar(40) NOT NULL, "
                           + "detail varchar(500) NOT NULL)",
                   "CREATE INDEX IF NOT EXISTS ix_audit_log_time ON audit_log(occurred_at)",
                   "CREATE INDEX IF NOT EXISTS ix_audit_log_action ON audit_log(action)")));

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
