package com.rideo.service;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;
import com.rideo.model.Incident;
import com.rideo.model.IncidentStatus;
import com.rideo.model.NotificationRecord;
import com.rideo.model.Review;
import com.rideo.model.Ride;
import com.rideo.model.RideComment;
import com.rideo.model.Role;
import com.rideo.model.User;
import com.rideo.pattern.observer.RideEvent;
import com.rideo.pattern.observer.RideEventBus;
import com.rideo.persistence.repo.BookingRepository;
import com.rideo.persistence.repo.CommunityRepository;
import com.rideo.persistence.repo.RideRepository;
import com.rideo.persistence.repo.UserRepository;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Manages mutual driver/passenger reviews, ride comments, incident reporting,
 * dispute resolution, and persistent notifications.
 */
public class CommunityService {

    private final CommunityRepository communityRepo;
    private final UserRepository userRepo;
    private final RideRepository rideRepo;
    private final BookingRepository bookingRepo;

    /**
     * Constructs a {@link CommunityService}.
     *
     * @param communityRepo community repository
     * @param userRepo user repository
     * @param rideRepo ride repository
     * @param bookingRepo booking repository
     */
    public CommunityService(CommunityRepository communityRepo, UserRepository userRepo,
                            RideRepository rideRepo, BookingRepository bookingRepo) {
        this.communityRepo = communityRepo;
        this.userRepo = userRepo;
        this.rideRepo = rideRepo;
        this.bookingRepo = bookingRepo;
    }

    /**
     * Submits a rating and review for either a driver (by passenger) or a passenger (by driver).
     *
     * @param rideId completed ride ID
     * @param reviewer authoring user
     * @param revieweeId target user ID
     * @param rating score 1-5
     * @param comment feedback text
     * @param driverReviewingPassenger true if driver reviews passenger
     * @return persisted {@link Review}
     */
    public Review submitReview(Long rideId, User reviewer, Long revieweeId, int rating,
                               String comment, boolean driverReviewingPassenger) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5 stars.");
        }
        if (reviewer.getId().equals(revieweeId)) {
            throw new IllegalArgumentException("You cannot rate yourself.");
        }
        if (communityRepo.hasReviewed(rideId, reviewer.getId(), revieweeId)) {
            throw new IllegalStateException("You have already reviewed this participant for this ride.");
        }
        Ride ride = rideRepo.findById(rideId)
            .orElseThrow(() -> new IllegalArgumentException("Ride not found."));
        User reviewee = userRepo.findById(revieweeId)
            .orElseThrow(() -> new IllegalArgumentException("User not found."));

        Review review = new Review(ride, reviewer, reviewee, rating,
            comment == null ? "" : comment.trim(), driverReviewingPassenger);
        Review saved = communityRepo.saveReview(review);

        reviewee.applyNewRating(rating);
        userRepo.save(reviewee);

        RideEventBus.getInstance().publish(RideEvent.now(
            "REVIEW",
            "New " + rating + "★ Review Received",
            reviewer.getName() + " rated you " + rating + "/5 on " + ride.getOrigin() + " -> " + ride.getDestination(),
            reviewee.getId(),
            ride.getId()
        ));
        return saved;
    }

    /**
     * Retrieves all reviews received by a user.
     *
     * @param userId reviewee ID
     * @return list of reviews
     */
    public List<Review> getReviewsForUser(Long userId) {
        return communityRepo.findReviewsForUser(userId);
    }

    /**
     * Checks whether a reviewer already rated a reviewee on a ride.
     *
     * @param rideId ride ID
     * @param reviewerId reviewer ID
     * @param revieweeId reviewee ID
     * @return true if already reviewed
     */
    public boolean hasReviewed(Long rideId, Long reviewerId, Long revieweeId) {
        return communityRepo.hasReviewed(rideId, reviewerId, revieweeId);
    }

    /**
     * Posts a comment or pickup question on a ride and notifies participants via the Observer bus.
     *
     * @param rideId ride ID
     * @param author commenting user
     * @param text comment content
     * @return persisted {@link RideComment}
     */
    public RideComment postComment(Long rideId, User author, String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Comment text cannot be empty.");
        }
        Ride ride = rideRepo.findById(rideId)
            .orElseThrow(() -> new IllegalArgumentException("Ride not found."));
        RideComment comment = new RideComment(ride, author, text.trim());
        RideComment saved = communityRepo.saveComment(comment);

        if (!ride.getDriver().getId().equals(author.getId())) {
            RideEventBus.getInstance().publish(RideEvent.now(
                "COMMENT",
                "New Comment on Your Ride",
                author.getName() + " asked on " + ride.getOrigin() + " -> " + ride.getDestination() + ": \"" + text.trim() + "\"",
                ride.getDriver().getId(),
                ride.getId()
            ));
        } else {
            for (Booking b : bookingRepo.findByRideId(rideId)) {
                if (b.getStatus() == BookingStatus.ACCEPTED || b.getStatus() == BookingStatus.REQUESTED) {
                    RideEventBus.getInstance().publish(RideEvent.now(
                        "COMMENT",
                        "Driver Replied on Ride",
                        author.getName() + ": \"" + text.trim() + "\"",
                        b.getPassenger().getId(),
                        ride.getId()
                    ));
                }
            }
        }
        return saved;
    }

    /**
     * Lists comments for a ride in chronological order.
     *
     * @param rideId ride ID
     * @return comments list
     */
    public List<RideComment> getComments(Long rideId) {
        return communityRepo.findCommentsByRide(rideId);
    }

    /**
     * Deletes a ride comment.
     *
     * @param commentId comment ID
     */
    public void deleteComment(Long commentId) {
        communityRepo.deleteComment(commentId);
    }

    /**
     * Reports a safety, no-show, or fare incident and alerts administrators.
     *
     * @param rideId optional ride ID
     * @param reporter reporting user
     * @param againstUserId optional user ID being reported
     * @param category incident category
     * @param description detailed description
     * @return persisted {@link Incident}
     */
    public Incident reportIncident(Long rideId, User reporter, Long againstUserId,
                                   String category, String description) {
        if (category == null || category.isBlank() || description == null || description.isBlank()) {
            throw new IllegalArgumentException("Category and description are required.");
        }
        Ride ride = rideId != null ? rideRepo.findById(rideId).orElse(null) : null;
        User against = againstUserId != null ? userRepo.findById(againstUserId).orElse(null) : null;
        Incident incident = new Incident(ride, reporter, against, category.trim(), description.trim());
        Incident saved = communityRepo.saveIncident(incident);

        for (User u : userRepo.findAll()) {
            if (u.getRole() == Role.ADMIN) {
                RideEventBus.getInstance().publish(RideEvent.now(
                    "DISPUTE",
                    "New Incident Reported",
                    reporter.getName() + " reported [" + category + "]: " + description.trim(),
                    u.getId(),
                    ride != null ? ride.getId() : null
                ));
            }
        }
        return saved;
    }

    /**
     * Resolves or updates an incident dispute as an administrator.
     *
     * @param admin acting administrator
     * @param incidentId incident ID
     * @param status target status
     * @param resolutionNote resolution explanation
     * @param suspendAgainstUser true to suspend the reported user
     * @return updated incident
     */
    public Incident resolveIncident(User admin, Long incidentId, IncidentStatus status,
                                    String resolutionNote, boolean suspendAgainstUser) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new SecurityException("Only administrators can manage disputes.");
        }
        Incident inc = communityRepo.findIncidentById(incidentId)
            .orElseThrow(() -> new IllegalArgumentException("Incident not found."));
        inc.setStatus(status);
        inc.setResolutionNote(resolutionNote == null ? "" : resolutionNote.trim());
        if (status == IncidentStatus.RESOLVED || status == IncidentStatus.DISMISSED) {
            inc.setResolvedAt(LocalDateTime.now());
        }
        Incident saved = communityRepo.saveIncident(inc);

        if (suspendAgainstUser && inc.getAgainstUser() != null && inc.getAgainstUser().getRole() != Role.ADMIN) {
            User target = inc.getAgainstUser();
            target.setActive(false);
            userRepo.save(target);
        }

        RideEventBus.getInstance().publish(RideEvent.now(
            "DISPUTE",
            "Dispute " + status.getLabel(),
            "Incident #" + inc.getId() + " (" + inc.getCategory() + ") marked " + status.getLabel()
                + (resolutionNote != null && !resolutionNote.isBlank() ? ": " + resolutionNote : ""),
            inc.getReporter().getId(),
            inc.getRide() != null ? inc.getRide().getId() : null
        ));
        return saved;
    }

    /**
     * Lists all incidents across the platform (Admin view).
     *
     * @return all incidents
     */
    public List<Incident> getAllIncidents() {
        return communityRepo.findAllIncidents();
    }

    /**
     * Lists incidents submitted by a specific user.
     *
     * @param userId reporter user ID
     * @return user's submitted incidents
     */
    public List<Incident> getIncidentsByReporter(Long userId) {
        return communityRepo.findIncidentsByReporter(userId);
    }

    /**
     * Lists persisted notifications for a user, newest first.
     *
     * @param userId recipient user ID
     * @return notifications
     */
    public List<NotificationRecord> getNotifications(Long userId) {
        return communityRepo.findNotificationsForUser(userId);
    }

    /**
     * Marks all notifications for a user as read.
     *
     * @param userId recipient user ID
     */
    public void markAllNotificationsRead(Long userId) {
        communityRepo.markAllRead(userId);
    }

    /**
     * Deletes a notification by ID.
     *
     * @param notificationId notification ID
     */
    public void deleteNotification(Long notificationId) {
        communityRepo.deleteNotification(notificationId);
    }
}
