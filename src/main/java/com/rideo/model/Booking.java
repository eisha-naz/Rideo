package com.rideo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;
import com.rideo.persistence.file.Identifiable;

/**
 * Represents a seat reservation request and its lifecycle state for a ride.
 */
@Entity
@Table(name = "bookings")
public class Booking implements Identifiable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "ride_id", nullable = false)
    private Ride ride;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "passenger_id", nullable = false)
    private User passenger;

    @Column(nullable = false)
    private int seatsRequested = 1;

    @Column(nullable = false, length = 160)
    private String pickupPoint;

    @Column(nullable = false)
    private double distanceKm = 10.0;

    @Column(nullable = false)
    private double fareShare = 0.0;

    @Column(nullable = false)
    private double cancellationFee = 0.0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.REQUESTED;

    @Column(nullable = false)
    private LocalDateTime requestedAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    /** Default constructor required by JPA/Hibernate. */
    public Booking() {
    }

    /**
     * Creates a new seat request booking.
     *
     * @param ride target ride
     * @param passenger requesting user
     * @param seatsRequested number of seats requested
     * @param pickupPoint passenger pickup spot
     * @param distanceKm approximate rider distance in km
     * @param fareShare initial estimated fare share
     */
    public Booking(Ride ride, User passenger, int seatsRequested, String pickupPoint,
                   double distanceKm, double fareShare) {
        this.ride = ride;
        this.passenger = passenger;
        this.seatsRequested = seatsRequested;
        this.pickupPoint = pickupPoint;
        this.distanceKm = distanceKm;
        this.fareShare = fareShare;
        this.status = BookingStatus.REQUESTED;
        this.requestedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Ride getRide() { return ride; }
    public void setRide(Ride ride) { this.ride = ride; }

    public User getPassenger() { return passenger; }
    public void setPassenger(User passenger) { this.passenger = passenger; }

    public int getSeatsRequested() { return seatsRequested; }
    public void setSeatsRequested(int seatsRequested) { this.seatsRequested = seatsRequested; }

    public String getPickupPoint() { return pickupPoint; }
    public void setPickupPoint(String pickupPoint) { this.pickupPoint = pickupPoint; }

    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }

    public double getFareShare() { return fareShare; }
    public void setFareShare(double fareShare) { this.fareShare = fareShare; }

    public double getCancellationFee() { return cancellationFee; }
    public void setCancellationFee(double cancellationFee) { this.cancellationFee = cancellationFee; }

    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Booking booking)) return false;
        return Objects.equals(id, booking.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
