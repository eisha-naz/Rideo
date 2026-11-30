package com.rideo.persistence.repo.impl;

import com.rideo.model.Incident;
import com.rideo.model.NotificationRecord;
import com.rideo.model.PlatformSettings;
import com.rideo.model.Review;
import com.rideo.model.RideComment;
import com.rideo.persistence.repo.CommunityRepository;
import com.rideo.persistence.repo.HibernateBaseRepository;
import java.util.List;
import java.util.Optional;

/**
 * Hibernate ORM implementation of {@link CommunityRepository}.
 */
public class HibernateCommunityRepository extends HibernateBaseRepository implements CommunityRepository {

    @Override
    public Review saveReview(Review review) {
        return inTransaction(session -> session.merge(review));
    }

    @Override
    public List<Review> findReviewsForUser(Long revieweeId) {
        return inSession(session -> session.createQuery(
                "FROM Review r WHERE r.reviewee.id = :uid ORDER BY r.createdAt DESC", Review.class)
            .setParameter("uid", revieweeId)
            .list());
    }

    @Override
    public boolean hasReviewed(Long rideId, Long reviewerId, Long revieweeId) {
        return inSession(session -> session.createQuery(
                "SELECT count(r) FROM Review r WHERE r.ride.id = :rid AND r.reviewer.id = :rr AND r.reviewee.id = :re",
                Long.class)
            .setParameter("rid", rideId)
            .setParameter("rr", reviewerId)
            .setParameter("re", revieweeId)
            .uniqueResult() > 0);
    }

    @Override
    public RideComment saveComment(RideComment comment) {
        return inTransaction(session -> session.merge(comment));
    }

    @Override
    public List<RideComment> findCommentsByRide(Long rideId) {
        return inSession(session -> session.createQuery(
                "FROM RideComment c WHERE c.ride.id = :rid ORDER BY c.createdAt ASC", RideComment.class)
            .setParameter("rid", rideId)
            .list());
    }

    @Override
    public void deleteComment(Long commentId) {
        executeVoid(session -> {
            RideComment c = session.get(RideComment.class, commentId);
            if (c != null) {
                session.remove(c);
            }
        });
    }

    @Override
    public Incident saveIncident(Incident incident) {
        return inTransaction(session -> session.merge(incident));
    }

    @Override
    public Optional<Incident> findIncidentById(Long id) {
        return inSession(session -> Optional.ofNullable(session.get(Incident.class, id)));
    }

    @Override
    public List<Incident> findAllIncidents() {
        return inSession(session -> session.createQuery(
            "FROM Incident i ORDER BY i.createdAt DESC", Incident.class).list());
    }

    @Override
    public List<Incident> findIncidentsByReporter(Long reporterId) {
        return inSession(session -> session.createQuery(
                "FROM Incident i WHERE i.reporter.id = :rid ORDER BY i.createdAt DESC", Incident.class)
            .setParameter("rid", reporterId)
            .list());
    }

    @Override
    public NotificationRecord saveNotification(NotificationRecord record) {
        return inTransaction(session -> session.merge(record));
    }

    @Override
    public List<NotificationRecord> findNotificationsForUser(Long userId) {
        return inSession(session -> session.createQuery(
                "FROM NotificationRecord n WHERE n.recipient.id = :uid ORDER BY n.createdAt DESC",
                NotificationRecord.class)
            .setParameter("uid", userId)
            .list());
    }

    @Override
    public void markAllRead(Long userId) {
        executeVoid(session -> session.createMutationQuery(
                "UPDATE NotificationRecord n SET n.readFlag = true WHERE n.recipient.id = :uid")
            .setParameter("uid", userId)
            .executeUpdate());
    }

    @Override
    public void deleteNotification(Long id) {
        executeVoid(session -> {
            NotificationRecord n = session.get(NotificationRecord.class, id);
            if (n != null) {
                session.remove(n);
            }
        });
    }

    @Override
    public PlatformSettings getSettings() {
        return inTransaction(session -> {
            PlatformSettings existing = session.get(PlatformSettings.class, 1L);
            if (existing == null) {
                existing = new PlatformSettings();
                session.persist(existing);
            }
            return existing;
        });
    }

    @Override
    public PlatformSettings saveSettings(PlatformSettings settings) {
        settings.setId(1L);
        return inTransaction(session -> session.merge(settings));
    }
}
