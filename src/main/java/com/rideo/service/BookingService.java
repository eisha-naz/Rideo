package com.rideo.service;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;
import com.rideo.model.PlatformSettings;
import com.rideo.model.Ride;
import com.rideo.model.User;
import com.rideo.pattern.observer.RideEvent;
import com.rideo.pattern.observer.RideEventBus;
import com.rideo.pattern.state.BookingState;
import com.rideo.pattern.state.RideState;
import com.rideo.pattern.strategy.CancellationPolicyStrategy;
import com.rideo.pattern.strategy.CostSharingStrategy;
import com.rideo.pattern.strategy.StrategyRegistry;
import com.rideo.persistence.jdbc.JdbcLedgerDao;
import com.rideo.persistence.repo.BookingRepository;
import com.rideo.persistence.repo.CommunityRepository;
import com.rideo.persistence.repo.RideRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Orchestrates seat requests, driver approvals/rejections, policy-based cancellations,
 * and dynamic travel cost-sharing recalculations.
 */
public class BookingService {

    private final BookingRepository bookingRepo;
    private final RideRepository rideRepo;
    private final CommunityRepository communityRepo;
    private final JdbcLedgerDao jdbcLedgerDao;

    /**
     * Constructs a {@link BookingService}.
     *
     * @param bookingRepo booking repository
     * @param rideRepo ride repository
     * @param communityRepo settings/community repository
     * @param jdbcLedgerDao JDBC transactional DAO
     */
    public BookingService(BookingRepository bookingRepo, RideRepository rideRepo,
                          CommunityRepository communityRepo, JdbcLedgerDao jdbcLedgerDao) {
        this.bookingRepo = bookingRepo;
        this.rideRepo = rideRepo;
        this.communityRepo = communityRepo;
        this.jdbcLedgerDao = jdbcLedgerDao;
    }

    /**
     * Estimates a passenger's fare share before submitting a seat request.
     *
     * @param ride target ride
     * @param seatsRequested seats requested
     * @param distanceKm distance in km
     * @return estimated fare in PKR
     */
    public double estimateFare(Ride ride, int seatsRequested, double distanceKm) {
        CostSharingStrategy strategy = StrategyRegistry.costStrategy(ride.getCostStrategy());
        return strategy.estimateShare(ride, seatsRequested, distanceKm);
    }

    /**
     * Submits a seat request on an open ride.
     *
     * @param rideId ride ID
     * @param passenger requesting student/faculty or driver
     * @param seatsRequested number of seats requested
     * @param pickupPoint pickup spot
     * @param distanceKm approximate rider trip distance
     * @return persisted {@link Booking}
     */
    public Booking requestSeats(Long rideId, User passenger, int seatsRequested,
                                String pickupPoint, double distanceKm) {
        Ride ride = rideRepo.findById(rideId)
            .orElseThrow(() -> new IllegalArgumentException("Ride not found."));
        if (ride.getDriver().getId().equals(passenger.getId())) {
            throw new IllegalArgumentException("You cannot book seats on your own ride.");
        }
        if (!RideState.of(ride).canAcceptBookings()) {
            throw new IllegalStateException("This ride is no longer accepting bookings.");
        }
        PlatformSettings settings = communityRepo.getSettings();
        if (seatsRequested < 1 || seatsRequested > settings.getMaxSeatsPerBooking()) {
            throw new IllegalArgumentException("You can request between 1 and "
                + settings.getMaxSeatsPerBooking() + " seats.");
        }
        if (seatsRequested > ride.getAvailableSeats()) {
            throw new IllegalArgumentException("Only " + ride.getAvailableSeats() + " seat(s) left.");
        }
        if (pickupPoint == null || pickupPoint.isBlank()) {
            throw new IllegalArgumentException("Please enter a pickup spot.");
        }

        boolean alreadyActive = bookingRepo.findByRideId(rideId).stream()
            .anyMatch(b -> b.getPassenger().getId().equals(passenger.getId())
                && (b.getStatus() == BookingStatus.REQUESTED
                || b.getStatus() == BookingStatus.ACCEPTED
                || b.getStatus() == BookingStatus.ONGOING));
        if (alreadyActive) {
            throw new IllegalStateException("You already have an active booking on this ride.");
        }

        double estFare = estimateFare(ride, seatsRequested, distanceKm);
        Booking booking = new Booking(ride, passenger, seatsRequested, pickupPoint.trim(),
            distanceKm > 0 ? distanceKm : ride.getRouteDistanceKm(), estFare);
        Booking saved = bookingRepo.save(booking);

        RideEventBus.getInstance().publish(RideEvent.now(
            "BOOKING",
            "New Seat Request",
            passenger.getName() + " requested " + seatsRequested + " seat(s) from " + pickupPoint.trim(),
            ride.getDriver().getId(),
            ride.getId()
        ));
        return saved;
    }

    /**
     * Approves a pending seat request using an atomic JDBC transaction and recalculates cost shares.
     *
     * @param bookingId booking ID
     * @param driver acting driver
     * @return updated booking
     */
    public Booking approveBooking(Long bookingId, User driver) {
        Booking booking = bookingRepo.findById(bookingId)
            .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        if (!booking.getRide().getDriver().getId().equals(driver.getId())) {
            throw new SecurityException("Only the ride's driver can approve bookings.");
        }
        // Validate via State pattern first
        BookingState.of(booking).accept(booking);

        // Perform atomic seat decrement + status update inside JDBC transaction
        jdbcLedgerDao.approveBookingAtomic(booking.getId(), booking.getRide().getId(),
            booking.getSeatsRequested());

        recalculateRideShares(booking.getRide().getId());

        Booking refreshed = bookingRepo.findById(bookingId).orElse(booking);
        RideEventBus.getInstance().publish(RideEvent.now(
            "BOOKING",
            "Seat Request Accepted",
            "Your booking for " + refreshed.getRide().getOrigin() + " -> "
                + refreshed.getRide().getDestination() + " was accepted!",
            refreshed.getPassenger().getId(),
            refreshed.getRide().getId()
        ));
        return refreshed;
    }

    /**
     * Rejects a pending seat request.
     *
     * @param bookingId booking ID
     * @param driver acting driver
     * @return updated booking
     */
    public Booking rejectBooking(Long bookingId, User driver) {
        Booking booking = bookingRepo.findById(bookingId)
            .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        if (!booking.getRide().getDriver().getId().equals(driver.getId())) {
            throw new SecurityException("Only the ride's driver can reject bookings.");
        }
        BookingState.of(booking).reject(booking);
        Booking saved = bookingRepo.save(booking);

        RideEventBus.getInstance().publish(RideEvent.now(
            "BOOKING",
            "Seat Request Declined",
            "Driver declined your seat request for " + saved.getRide().getOrigin() + " -> "
                + saved.getRide().getDestination(),
            saved.getPassenger().getId(),
            saved.getRide().getId()
        ));
        return saved;
    }

    /**
     * Previews the cancellation fee according to the active administrator-configured policy.
     *
     * @param booking booking to evaluate
     * @param atTime cancellation timestamp
     * @return fee in PKR
     */
    public double previewCancellationFee(Booking booking, LocalDateTime atTime) {
        if (booking.getStatus() == BookingStatus.REQUESTED) {
            return 0.0; // Unconfirmed requests cancel free of charge
        }
        PlatformSettings settings = communityRepo.getSettings();
        CancellationPolicyStrategy policy = StrategyRegistry.cancellationPolicy(settings.getActiveCancellationPolicy());
        return policy.calculatePenalty(booking.getFareShare(), booking.getRide().getDepartureTime(), atTime);
    }

    /**
     * Cancels a booking under the active administrator cancellation policy, releasing reserved seats atomically.
     *
     * @param bookingId booking ID
     * @param actor acting user (passenger or driver)
     * @return updated booking
     */
    public Booking cancelBooking(Long bookingId, User actor) {
        return cancelBookingAt(bookingId, actor, LocalDateTime.now());
    }

    /**
     * Cancels a booking at a specific timestamp (supports deterministic policy testing).
     *
     * @param bookingId booking ID
     * @param actor acting user
     * @param cancelledAt timestamp of cancellation
     * @return updated booking
     */
    public Booking cancelBookingAt(Long bookingId, User actor, LocalDateTime cancelledAt) {
        Booking booking = bookingRepo.findById(bookingId)
            .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        boolean isPassenger = booking.getPassenger().getId().equals(actor.getId());
        boolean isDriver = booking.getRide().getDriver().getId().equals(actor.getId());
        if (!isPassenger && !isDriver) {
            throw new SecurityException("Not authorized to cancel this booking.");
        }
        boolean wasAccepted = booking.getStatus() == BookingStatus.ACCEPTED;
        double fee = isDriver ? 0.0 : previewCancellationFee(booking, cancelledAt);

        BookingState.of(booking).cancel(booking, fee);
        int seatsToRelease = wasAccepted ? booking.getSeatsRequested() : 0;
        jdbcLedgerDao.cancelBookingAtomic(booking.getId(), booking.getRide().getId(), seatsToRelease, fee);

        if (wasAccepted) {
            recalculateRideShares(booking.getRide().getId());
        }

        Booking refreshed = bookingRepo.findById(bookingId).orElse(booking);
        Long notifyTarget = isPassenger ? refreshed.getRide().getDriver().getId()
            : refreshed.getPassenger().getId();
        RideEventBus.getInstance().publish(RideEvent.now(
            "BOOKING",
            "Booking Cancelled",
            actor.getName() + " cancelled booking #" + refreshed.getId()
                + (fee > 0 ? " (Policy fee: PKR " + fee + ")" : ""),
            notifyTarget,
            refreshed.getRide().getId()
        ));
        return refreshed;
    }

    /**
     * Recalculates and persists fare shares for all accepted/ongoing bookings on a ride.
     *
     * @param rideId ride ID
     */
    public void recalculateRideShares(Long rideId) {
        Ride ride = rideRepo.findById(rideId).orElse(null);
        if (ride == null) {
            return;
        }
        List<Booking> active = bookingRepo.findByRideId(rideId).stream()
            .filter(b -> b.getStatus() == BookingStatus.ACCEPTED
                || b.getStatus() == BookingStatus.ONGOING
                || b.getStatus() == BookingStatus.COMPLETED)
            .toList();
        if (active.isEmpty()) {
            return;
        }
        CostSharingStrategy strategy = StrategyRegistry.costStrategy(ride.getCostStrategy());
        Map<Long, Double> shares = strategy.allocateShares(ride, active);
        for (Booking b : active) {
            Double updated = shares.get(b.getId());
            if (updated != null && Double.compare(updated, b.getFareShare()) != 0) {
                b.setFareShare(updated);
                bookingRepo.save(b);
            }
        }
    }

    /**
     * Lists all bookings placed by a passenger.
     *
     * @param passengerId user ID
     * @return passenger bookings
     */
    public List<Booking> getPassengerBookings(Long passengerId) {
        return bookingRepo.findByPassengerId(passengerId);
    }

    /**
     * Lists all pending seat requests awaiting a driver's approval.
     *
     * @param driverId driver user ID
     * @return pending bookings
     */
    public List<Booking> getPendingDriverRequests(Long driverId) {
        return bookingRepo.findPendingForDriver(driverId);
    }

    /**
     * Lists all bookings associated with a ride.
     *
     * @param rideId ride ID
     * @return bookings on that ride
     */
    public List<Booking> getBookingsForRide(Long rideId) {
        return bookingRepo.findByRideId(rideId);
    }

    /**
     * Lists all bookings on the platform.
     *
     * @return all bookings
     */
    public List<Booking> getAllBookings() {
        return bookingRepo.findAll();
    }
}
