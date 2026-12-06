
package com.team.campuslib.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public final class DatabaseManager {

    private static final String PERSISTENCE_UNIT_NAME =
            "campuslib-persistence";

    private final EntityManagerFactory entityManagerFactory;

    private DatabaseManager() {
        entityManagerFactory =
                Persistence.createEntityManagerFactory(
                        PERSISTENCE_UNIT_NAME
                );
        DatabaseMigrator.run(entityManagerFactory);
        ensureIndexes();
    }

    private static final String[] INDEX_SQL = {
            "CREATE UNIQUE INDEX IF NOT EXISTS ux_users_member_id ON users(member_id)",
            "CREATE UNIQUE INDEX IF NOT EXISTS ux_members_email ON members(email)"
    };

    private void ensureIndexes() {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            for (String sql : INDEX_SQL) {
                var tx = em.getTransaction();
                try {
                    tx.begin();
                    em.createNativeQuery(sql).executeUpdate();
                    tx.commit();
                } catch (RuntimeException e) {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                    System.err.println("Could not create index (duplicate data?): "
                            + e.getMessage());
                }
            }
        } finally {
            em.close();
        }
    }

    private static class Holder {
        private static final DatabaseManager INSTANCE =
                new DatabaseManager();
    }

    public static DatabaseManager getInstance() {
        return Holder.INSTANCE;
    }

    public EntityManager createEntityManager() {
        if (!entityManagerFactory.isOpen()) {
            throw new IllegalStateException(
                    "The database connection factory is closed."
            );
        }

        return entityManagerFactory.createEntityManager();
    }

    public void shutdown() {
        if (entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
        }
    }
}
