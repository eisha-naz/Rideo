package com.rideo.persistence.repo.impl.file;

import com.rideo.model.Incident;
import com.rideo.model.NotificationRecord;
import com.rideo.model.PlatformSettings;
import com.rideo.model.Review;
import com.rideo.model.RideComment;
import com.rideo.persistence.file.FileStore;
import com.rideo.persistence.repo.CommunityRepository;
import java.util.List;
import java.util.Optional;

/**
 * File-based implementation of {@link CommunityRepository}. Uses Java serialization
 * instead of SQL/Hibernate — no database required.
 */
public class FileCommunityRepository implements CommunityRepository {

    // --- Reviews ---
    @Override
    public Review saveReview(Review review) {
        if (review.getId() == null) {
            review.setId(FileStore.nextId(Review.class));
        }
        FileStore.save(Review.class, review);
        return review;
    }

    @Override
    public List<Review> findReviewsForUser(Long revieweeId) {
        return FileStore.findAll(Review.class).stream()
                .filter(r -> r.getReviewee() != null && r.getReviewee().getId() != null
                        && r.getReviewee().getId().equals(revieweeId))
                .toList();
    }

    @Override
    public boolean hasReviewed(Long rideId, Long reviewerId, Long revieweeId) {
        return FileStore.findAll(Review.class).stream()
                .anyMatch(r -> r.getRide() != null && r.getRide().getId() != null
                        && r.getRide().getId().equals(rideId)
                        && r.getReviewer() != null && r.getReviewer().getId() != null
                        && r.getReviewer().getId().equals(reviewerId)
                        && r.getReviewee() != null && r.getReviewee().getId() != null
                        && r.getReviewee().getId().equals(revieweeId));
    }

    // --- Comments ---
    @Override
    public RideComment saveComment(RideComment comment) {
        if (comment.getId() == null) {
            comment.setId(FileStore.nextId(RideComment.class));
        }
        FileStore.save(RideComment.class, comment);
        return comment;
    }

    @Override
    public List<RideComment> findCommentsByRide(Long rideId) {
        return FileStore.findAll(RideComment.class).stream()
                .filter(c -> c.getRide() != null && c.getRide().getId() != null
                        && c.getRide().getId().equals(rideId))
                .toList();
    }

    @Override
    public void deleteComment(Long commentId) {
        FileStore.deleteById(RideComment.class, commentId);
    }

    // --- Incidents ---
    @Override
    public Incident saveIncident(Incident incident) {
        if (incident.getId() == null) {
            incident.setId(FileStore.nextId(Incident.class));
        }
        FileStore.save(Incident.class, incident);
        return incident;
    }

    @Override
    public Optional<Incident> findIncidentById(Long id) {
        return FileStore.findById(Incident.class, id);
    }

    @Override
    public List<Incident> findAllIncidents() {
        return FileStore.findAll(Incident.class);
    }

    @Override
    public List<Incident> findIncidentsByReporter(Long reporterId) {
        return FileStore.findAll(Incident.class).stream()
                .filter(i -> i.getReporter() != null && i.getReporter().getId() != null
                        && i.getReporter().getId().equals(reporterId))
                .toList();
    }

    // --- Notifications ---
    @Override
    public NotificationRecord saveNotification(NotificationRecord record) {
        if (record.getId() == null) {
            record.setId(FileStore.nextId(NotificationRecord.class));
        }
        FileStore.save(NotificationRecord.class, record);
        return record;
    }

    @Override
    public List<NotificationRecord> findNotificationsForUser(Long userId) {
        return FileStore.findAll(NotificationRecord.class).stream()
                .filter(n -> n.getRecipient() != null && n.getRecipient().getId() != null
                        && n.getRecipient().getId().equals(userId))
                .toList();
    }

    @Override
    public void markAllRead(Long userId) {
        List<NotificationRecord> list = FileStore.findAll(NotificationRecord.class);
        boolean changed = false;
        for (NotificationRecord n : list) {
            if (n.getRecipient() != null && n.getRecipient().getId() != null
                    && n.getRecipient().getId().equals(userId)
                    && !n.isReadFlag()) {
                n.setReadFlag(true);
                changed = true;
            }
        }
        if (changed) {
            FileStore.saveList(NotificationRecord.class, list);
        }
    }

    @Override
    public void deleteNotification(Long id) {
        FileStore.deleteById(NotificationRecord.class, id);
    }

    // --- Settings ---
    @Override
    public PlatformSettings getSettings() {
        List<PlatformSettings> list = FileStore.findAll(PlatformSettings.class);
        if (list.isEmpty()) {
            PlatformSettings defaults = new PlatformSettings();
            defaults.setId(1L);
            return saveSettings(defaults);
        }
        return list.get(0);
    }

    @Override
    public PlatformSettings saveSettings(PlatformSettings settings) {
        if (settings.getId() == null) {
            settings.setId(1L);
        }
        FileStore.save(PlatformSettings.class, settings);
        return settings;
    }
}