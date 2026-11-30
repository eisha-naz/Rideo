package com.rideo.persistence.repo;

import com.rideo.persistence.HibernateUtil;
import java.util.function.Consumer;
import java.util.function.Function;
import org.hibernate.Session;
import org.hibernate.Transaction;

/**
 * Shared Hibernate transaction helper eliminating repetitive session/rollback boilerplate.
 */
public abstract class HibernateBaseRepository {

    /**
     * Executes a read-only or query unit of work within a Hibernate session.
     *
     * @param work callback accepting an open {@link Session}
     * @param <R> return type
     * @return query result
     */
    protected <R> R inSession(Function<Session, R> work) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return work.apply(session);
        }
    }

    /**
     * Executes a mutating unit of work inside a Hibernate transaction with automatic rollback on failure.
     *
     * @param work callback accepting an open {@link Session}
     * @param <R> return type
     * @return persisted or updated result
     */
    protected <R> R inTransaction(Function<Session, R> work) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            R result = work.apply(session);
            tx.commit();
            return result;
        } catch (RuntimeException ex) {
            if (tx != null && tx.isActive()) {
                try {
                    tx.rollback();
                } catch (RuntimeException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
            }
            throw ex;
        }
    }

    /**
     * Executes a void mutating unit of work inside a Hibernate transaction.
     *
     * @param work callback accepting an open {@link Session}
     */
    protected void executeVoid(Consumer<Session> work) {
        inTransaction(session -> {
            work.accept(session);
            return null;
        });
    }
}
