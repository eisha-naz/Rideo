package com.rideo.persistence.repo.impl;

import com.rideo.model.User;
import com.rideo.persistence.repo.HibernateBaseRepository;
import com.rideo.persistence.repo.UserRepository;
import java.util.List;
import java.util.Optional;

/**
 * Hibernate ORM implementation of {@link UserRepository}.
 */
public class HibernateUserRepository extends HibernateBaseRepository implements UserRepository {

    @Override
    public User save(User user) {
        return inTransaction(session -> session.merge(user));
    }

    @Override
    public Optional<User> findById(Long id) {
        return inSession(session -> Optional.ofNullable(session.get(User.class, id)));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return inSession(session -> session.createQuery(
                "FROM User u WHERE lower(u.email) = :email", User.class)
            .setParameter("email", email.trim().toLowerCase())
            .uniqueResultOptional());
    }

    @Override
    public List<User> findAll() {
        return inSession(session -> session.createQuery(
            "FROM User u ORDER BY u.id ASC", User.class).list());
    }

    @Override
    public long count() {
        return inSession(session -> session.createQuery(
            "SELECT count(u) FROM User u", Long.class).uniqueResult());
    }
}
