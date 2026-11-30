package com.rideo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;
import com.rideo.persistence.file.Identifiable;

/**
 * Represents a mutual rating and review left after a completed ride
 * (passenger reviewing driver or driver reviewing passenger).
 */
@Entity
@Table(name = "reviews")
public class Review implements Identifiable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "ride_id", nullable = false)
    private Ride ride;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "reviewer_id", nullable = false)
    private User reviewer;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "reviewee_id", nullable = false)
    private User reviewee;

    @Column(nullable = false)
    private int rating;

    @Column(length = 500)
    private String comment;

    @Column(nullable = false)
    private boolean driverReviewingPassenger;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Default constructor required by JPA/Hibernate. */
    public Review() {
    }

    /**
     * Constructs a new review between ride participants.
     *
     * @param ride associated ride
     * @param reviewer authoring user
     * @param reviewee rated user
     * @param rating star rating from 1 to 5
     * @param comment textual feedback
     * @param driverReviewingPassenger true if driver rates passenger, false if passenger rates driver
     */
    public Review(Ride ride, User reviewer, User reviewee, int rating,
                  String comment, boolean driverReviewingPassenger) {
        this.ride = ride;
        this.reviewer = reviewer;
        this.reviewee = reviewee;
        this.rating = Math.max(1, Math.min(5, rating));
        this.comment = comment;
        this.driverReviewingPassenger = driverReviewingPassenger;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Ride getRide() { return ride; }
    public void setRide(Ride ride) { this.ride = ride; }

    public User getReviewer() { return reviewer; }
    public void setReviewer(User reviewer) { this.reviewer = reviewer; }

    public User getReviewee() { return reviewee; }
    public void setReviewee(User reviewee) { this.reviewee = reviewee; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public boolean isDriverReviewingPassenger() { return driverReviewingPassenger; }
    public void setDriverReviewingPassenger(boolean driverReviewingPassenger) {
        this.driverReviewingPassenger = driverReviewingPassenger;
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Review review)) return false;
        return Objects.equals(id, review.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
