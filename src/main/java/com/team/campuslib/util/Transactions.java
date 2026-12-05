package com.team.campuslib.util;

import jakarta.persistence.EntityManager;

import java.util.function.Function;

public final class Transactions {

    private Transactions() {
    }

    public static <T> T read(Function<EntityManager, T> work) {
        EntityManager em = DatabaseManager.getInstance().createEntityManager();
        try {
            return work.apply(em);
        } finally {
            em.close();
        }
    }

    public static <T> T write(Function<EntityManager, T> work) {
        EntityManager em = DatabaseManager.getInstance().createEntityManager();
        var tx = em.getTransaction();
        try {
            tx.begin();
            T result = work.apply(em);
            tx.commit();
            return result;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw translate(e);
        } finally {
            em.close();
        }
    }

    private static RuntimeException translate(RuntimeException e) {
        Throwable t = e;
        for (int depth = 0; t != null && depth < 10; depth++) {
            String m = t.getMessage();
            if (m != null && m.contains("UNIQUE constraint failed")) {
                if (m.contains("username")) {
                    return new IllegalArgumentException("This username is already taken.");
                }
                if (m.contains("member_id")) {
                    return new IllegalArgumentException("This member already has a user account.");
                }
                if (m.contains("email")) {
                    return new IllegalArgumentException("A member with this email already exists.");
                }
                if (m.contains("isbn")) {
                    return new IllegalArgumentException("A book with this ISBN already exists.");
                }
                return new IllegalArgumentException("This record already exists.");
            }
            t = t.getCause();
        }
        return e;
    }
}
