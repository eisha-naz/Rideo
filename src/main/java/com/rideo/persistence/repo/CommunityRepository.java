package com.rideo.persistence.repo;

import com.rideo.model.Incident;
import com.rideo.model.NotificationRecord;
import com.rideo.model.PlatformSettings;
import com.rideo.model.Review;
import com.rideo.model.RideComment;
import java.util.List;
import java.util.Optional;

/**
 * Unified persistence contract for community engagement, governance, and notification entities.
 */
public interface CommunityRepository {
    Review saveReview(Review review);
    List<Review> findReviewsForUser(Long revieweeId);
    boolean hasReviewed(Long rideId, Long reviewerId, Long revieweeId);

    RideComment saveComment(RideComment comment);
    List<RideComment> findCommentsByRide(Long rideId);
    void deleteComment(Long commentId);

    Incident saveIncident(Incident incident);
    Optional<Incident> findIncidentById(Long id);
    List<Incident> findAllIncidents();
    List<Incident> findIncidentsByReporter(Long reporterId);

    NotificationRecord saveNotification(NotificationRecord record);
    List<NotificationRecord> findNotificationsForUser(Long userId);
    void markAllRead(Long userId);
    void deleteNotification(Long id);

    PlatformSettings getSettings();
    PlatformSettings saveSettings(PlatformSettings settings);
}
