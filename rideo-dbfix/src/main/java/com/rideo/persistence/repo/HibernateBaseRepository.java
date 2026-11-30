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
        return inTransaction(work);
    }

    protected <R> R inTransaction(Function<Session, R> work) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            R result = work.apply(session);
            tx.commit();
            return result;
        } catch (RuntimeException ex) {
            try {
                if (tx != null && tx.isActive()) {
                    tx.rollback();
                }
            } catch (RuntimeException ignored) {
                // keep the original error, not the rollback failure
            }
            throw ex;
        }
    }

    protected void executeVoid(Consumer<Session> work) {
        inTransaction(session -> {
            work.accept(session);
            return null;
        });
    }
}
