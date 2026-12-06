package com.team.campuslib.repository;

import com.team.campuslib.model.User;

import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

public class UserRepository {

    private final EntityManager entityManager;

    public UserRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Optional<User> findByUsername(String username) {
        List<User> result = entityManager
                .createQuery(
                        "SELECT u FROM User u WHERE LOWER(u.username) = :name",
                        User.class)
                .setParameter("name", username.toLowerCase())
                .getResultList();

        return result.stream().findFirst();
    }

    public boolean existsByMemberId(Long memberId) {
        Long count = entityManager
                .createQuery(
                        "SELECT COUNT(u) FROM User u WHERE u.memberId = :memberId",
                        Long.class)
                .setParameter("memberId", memberId)
                .getSingleResult();

        return count > 0;
    }

    public java.util.Set<Long> findMemberIdsWithAccounts() {
        return new java.util.HashSet<>(entityManager
                .createQuery(
                        "SELECT u.memberId FROM User u WHERE u.memberId IS NOT NULL",
                        Long.class)
                .getResultList());
    }

    public long count() {
        return entityManager
                .createQuery("SELECT COUNT(u) FROM User u", Long.class)
                .getSingleResult();
    }

    public void save(User user) {
        entityManager.persist(user);
    }

    public Optional<User> findByMemberId(Long memberId) {
        return entityManager
                .createQuery(
                        "SELECT u FROM User u WHERE u.memberId = :memberId",
                        User.class)
                .setParameter("memberId", memberId)
                .getResultList()
                .stream()
                .findFirst();
    }

    public void delete(User user) {
        entityManager.remove(
                entityManager.contains(user) ? user : entityManager.merge(user));
    }
}
