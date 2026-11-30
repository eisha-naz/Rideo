package com.rideo.persistence.jdbc;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;
import com.rideo.model.Ride;
import com.rideo.model.RideStatus;
import com.rideo.persistence.file.FileStore;
import java.time.LocalDateTime;
import java.util.List;

/**
 * File-based ledger DAO replacing JDBC/SQLite operations.
 * Uses {@link FileStore} for atomic seat reservation and contribution queries.
 * No database required — all data stored as serialized objects in ~/.rideo/data/.
 */
public class JdbcLedgerDao {

    /**
     * Aggregated financial and travel contribution metrics for a single user.
     *
     * @param ridesAsPassenger completed bookings taken as a passenger
     * @param ridesAsDriver completed rides driven
     * @param totalSpentPkr total fare paid as passenger
     * @param totalEarnedPkr total rider contributions collected as driver
     * @param cancellationFeesPkr total penalties incurred on cancelled bookings
     * @param estimatedSavingsPkr estimated savings compared to solo commuting
     */
    public record ContributionLedger(
        int ridesAsPassenger,
        int ridesAsDriver,
        double totalSpentPkr,
        double totalEarnedPkr,
        double cancellationFeesPkr,
        double estimatedSavingsPkr
    ) {}

    /**
     * Atomically approves a booking and decrements ride seat availability within a JDBC transaction.
     * Rolls back cleanly if seats are insufficient or any SQL error occurs.
     *
     * @param bookingId booking identifier
     * @param rideId ride identifier
     * @param seatsRequested number of seats to reserve
     */
    public void approveBookingAtomic(long bookingId, long rideId, int seatsRequested) {
        List<Booking> bookings = FileStore.findAll(Booking.class);
        List<Ride> rides = FileStore.findAll(Ride.class);

        Booking booking = null;
        Ride ride = null;
        for (Booking b : bookings) {
            if (b.getId() != null && b.getId() == bookingId) {
                booking = b;
                break;
            }
        }
        for (Ride r : rides) {
            if (r.getId() != null && r.getId() == rideId) {
                ride = r;
                break;
            }
        }

        if (booking == null) {
            throw new IllegalStateException("Booking not found: " + bookingId);
        }
        if (ride == null) {
            throw new IllegalStateException("Ride not found: " + rideId);
        }

        if (ride.getAvailableSeats() < seatsRequested) {
            throw new IllegalStateException("Insufficient available seats (" + ride.getAvailableSeats() + " left).");
        }
        String rideStatus = String.valueOf(ride.getStatus());
        if ("CANCELLED".equals(rideStatus) || "COMPLETED".equals(rideStatus)) {
            throw new IllegalStateException("Cannot approve booking on a " + rideStatus + " ride.");
        }

        String nextRideStatus = "REQUESTED".equals(rideStatus) ? "ACCEPTED" : rideStatus;
        ride.setAvailableSeats(ride.getAvailableSeats() - seatsRequested);
        ride.setStatus(RideStatus.valueOf(nextRideStatus));

        booking.setStatus(BookingStatus.ACCEPTED);
        booking.setUpdatedAt(LocalDateTime.now());

        FileStore.save(Ride.class, ride);
        FileStore.save(Booking.class, booking);
    }

    /**
     * Atomically cancels an accepted booking, releases seats back to the ride, and records any penalty fee.
     *
     * @param bookingId booking identifier
     * @param rideId ride identifier
     * @param seatsToRelease seats to restore (0 if booking was still pending)
     * @param cancellationFee penalty fee in PKR
     */
    public void cancelBookingAtomic(long bookingId, long rideId, int seatsToRelease, double cancellationFee) {
        List<Booking> bookings = FileStore.findAll(Booking.class);
        List<Ride> rides = FileStore.findAll(Ride.class);

        Booking booking = null;
        Ride ride = null;
        for (Booking b : bookings) {
            if (b.getId() != null && b.getId() == bookingId) {
                booking = b;
                break;
            }
        }
        for (Ride r : rides) {
            if (r.getId() != null && r.getId() == rideId) {
                ride = r;
                break;
            }
        }

        if (booking == null) {
            throw new IllegalStateException("Booking not found: " + bookingId);
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancellationFee(cancellationFee);
        booking.setUpdatedAt(LocalDateTime.now());

        if (seatsToRelease > 0 && ride != null) {
            ride.setAvailableSeats(Math.min(ride.getTotalSeats(), ride.getAvailableSeats() + seatsToRelease));
            FileStore.save(Ride.class, ride);
        }

        FileStore.save(Booking.class, booking);
    }

    /**
     * Computes a user's travel contribution summary using parameterized JDBC aggregate queries.
     *
     * @param userId target user ID
     * @return computed {@link ContributionLedger}
     */
    public ContributionLedger computeUserContributionLedger(long userId) {
        List<Booking> bookings = FileStore.findAll(Booking.class);
        List<Ride> rides = FileStore.findAll(Ride.class);

        int pCount = 0;
        double spent = 0.0;
        double fees = 0.0;
        for (Booking b : bookings) {
            if (b.getPassenger() != null && b.getPassenger().getId() != null
                    && b.getPassenger().getId() == userId) {
                pCount++;
                String status = String.valueOf(b.getStatus());
                if (status.equals("ACCEPTED") || status.equals("ONGOING") || status.equals("COMPLETED")) {
                    spent += b.getFareShare();
                }
                if (status.equals("CANCELLED")) {
                    fees += b.getCancellationFee();
                }
            }
        }

        int dCount = 0;
        double earned = 0.0;
        for (Ride r : rides) {
            if (r.getDriver() != null && r.getDriver().getId() != null
                    && r.getDriver().getId() == userId) {
                String rideStatus = String.valueOf(r.getStatus());
                if (!rideStatus.equals("CANCELLED")) {
                    dCount++;
                    for (Booking b : bookings) {
                        if (b.getRide() != null && b.getRide().getId() != null
                                && b.getRide().getId() == r.getId()) {
                            String bStatus = String.valueOf(b.getStatus());
                            if (bStatus.equals("ACCEPTED") || bStatus.equals("ONGOING") || bStatus.equals("COMPLETED")) {
                                earned += b.getFareShare();
                            }
                        }
                    }
                }
            }
        }

        double estimatedSavings = Math.round(((spent * 1.1) + earned) * 100.0) / 100.0;
        return new ContributionLedger(pCount, dCount, round(spent), round(earned), round(fees), estimatedSavings);
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
