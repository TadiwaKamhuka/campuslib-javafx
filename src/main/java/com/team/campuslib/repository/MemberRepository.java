package com.team.campuslib.repository;

import com.team.campuslib.model.Member;

import jakarta.persistence.EntityManager;

import java.util.Locale;
import java.util.List;
import java.util.Optional;

public class MemberRepository {

    private final EntityManager entityManager;

    public MemberRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public List<Member> findAll() {
        return entityManager
                .createQuery(
                        "SELECT m FROM Member m WHERE m.deleted = false ORDER BY m.fullName",
                        Member.class)
                .getResultList();
    }

    public Optional<Member> findById(Long id) {
        return Optional.ofNullable(entityManager.find(Member.class, id));
    }

    public List<Member> search(String query) {
        return entityManager
                .createQuery(
                        "SELECT m FROM Member m "
                                + "WHERE m.deleted = false AND (LOWER(m.fullName) LIKE :q "
                                + "OR LOWER(m.email) LIKE :q "
                                + "OR LOWER(m.phone) LIKE :q) "
                                + "ORDER BY m.fullName",
                        Member.class)
                .setParameter("q", "%" + query.toLowerCase().trim() + "%")
                .getResultList();
    }

    public boolean existsByEmail(String email, Long excludeId) {
        Long count = entityManager
                .createQuery(
                        "SELECT COUNT(m) FROM Member m "
                                + "WHERE LOWER(m.email) = :email AND m.id <> :id",
                        Long.class)
                .setParameter("email", email.toLowerCase(Locale.ROOT))
                .setParameter("id", excludeId == null ? -1L : excludeId)
                .getSingleResult();

        return count > 0;
    }

    public long countOpenLoans(Long memberId) {
        return entityManager
                .createQuery(
                        "SELECT COUNT(l) FROM Loan l "
                                + "WHERE l.member.id = :id AND l.returnDate IS NULL",
                        Long.class)
                .setParameter("id", memberId)
                .getSingleResult();
    }

    public long countLoans(Long memberId) {
        return entityManager
                .createQuery(
                        "SELECT COUNT(l) FROM Loan l WHERE l.member.id = :id",
                        Long.class)
                .setParameter("id", memberId)
                .getSingleResult();
    }

    public long count() {
        return entityManager
                .createQuery("SELECT COUNT(m) FROM Member m WHERE m.deleted = false", Long.class)
                .getSingleResult();
    }

    public void save(Member member) {
        entityManager.persist(member);
    }

    public Member update(Member member) {
        return entityManager.merge(member);
    }

    public void deleteById(Long id) {
        Member member = entityManager.find(Member.class, id);

        if (member != null) {
            entityManager.remove(member);
        }
    }

    public List<com.team.campuslib.dto.MemberRow> findRows() {
        return entityManager
                .createQuery(
                        "SELECT new com.team.campuslib.dto.MemberRow("
                                + "m.id, m.fullName, m.email, m.phone, m.active, "
                                + "u.username, u.active, "
                                + "(SELECT COUNT(l) FROM Loan l "
                                + "WHERE l.member.id = m.id AND l.returnDate IS NULL)) "
                                + "FROM Member m LEFT JOIN User u ON u.memberId = m.id WHERE m.deleted = false "
                                + "ORDER BY m.fullName",
                        com.team.campuslib.dto.MemberRow.class)
                .getResultList();
    }
}
