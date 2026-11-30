package com.rideo.service;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;
import com.rideo.model.CostStrategyType;
import com.rideo.model.Ride;
import com.rideo.model.RideStatus;
import com.rideo.model.User;
import com.rideo.model.Vehicle;
import com.rideo.pattern.factory.EntityFactory;
import com.rideo.pattern.observer.RideEvent;
import com.rideo.pattern.observer.RideEventBus;
import com.rideo.pattern.state.BookingState;
import com.rideo.pattern.state.RideState;
import com.rideo.persistence.repo.BookingRepository;
import com.rideo.persistence.repo.RideRepository;
import com.rideo.persistence.repo.VehicleRepository;
import com.rideo.serialization.SerializationStore;
import com.rideo.serialization.TripReceipt;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Manages publishing, editing, searching, and lifecycle progression of shared rides.
 */
public class RideService {

    private final RideRepository rideRepo;
    private final VehicleRepository vehicleRepo;
    private final BookingRepository bookingRepo;
    private final SerializationStore serializationStore;

    /**
     * Constructs a {@link RideService}.
     *
     * @param rideRepo ride repository
     * @param vehicleRepo vehicle repository
     * @param bookingRepo booking repository
     * @param serializationStore serialization store for receipts
     */
    public RideService(RideRepository rideRepo, VehicleRepository vehicleRepo,
                       BookingRepository bookingRepo, SerializationStore serializationStore) {
        this.rideRepo = rideRepo;
        this.vehicleRepo = vehicleRepo;
        this.bookingRepo = bookingRepo;
        this.serializationStore = serializationStore;
    }

    /**
     * Publishes a new shared ride created via {@link EntityFactory}.
     *
     * @param driver publishing driver
     * @param vehicleId selected vehicle ID
     * @param origin starting hub
     * @param destination destination hub
     * @param departureTime scheduled departure timestamp
     * @param seatsOffered seats offered
     * @param totalCost total trip cost in PKR
     * @param distanceKm route distance in km
     * @param strategy cost-sharing strategy
     * @param notes optional ride instructions
     * @return saved ride
     */
    public Ride publishRide(User driver, Long vehicleId, String origin, String destination,
                            LocalDateTime departureTime, int seatsOffered, double totalCost,
                            double distanceKm, CostStrategyType strategy, String notes) {
        Vehicle vehicle = vehicleRepo.findById(vehicleId)
            .orElseThrow(() -> new IllegalArgumentException("Please select a valid vehicle."));
        if (!vehicle.getOwner().getId().equals(driver.getId())) {
            throw new SecurityException("Selected vehicle does not belong to you.");
        }
        Ride ride = EntityFactory.createRide(driver, vehicle, origin, destination,
            departureTime, seatsOffered, totalCost, distanceKm, strategy, notes);
        Ride saved = rideRepo.save(ride);
        RideEventBus.getInstance().publish(RideEvent.now(
            "RIDE",
            "Ride Published",
            driver.getName() + " published " + saved.getOrigin() + " -> " + saved.getDestination(),
            driver.getId(),
            saved.getId()
        ));
        return saved;
    }

    /**
     * Edits a ride if its current {@link RideState} allows modification.
     *
     * @param rideId ride ID
     * @param driverId acting driver ID
     * @param origin updated origin
     * @param destination updated destination
     * @param departureTime updated departure time
     * @param totalCost updated total cost
     * @param strategy updated strategy
     * @param notes updated notes
     * @return updated ride
     */
    public Ride editRide(Long rideId, Long driverId, String origin, String destination,
                         LocalDateTime departureTime, double totalCost,
                         CostStrategyType strategy, String notes) {
        Ride ride = rideRepo.findById(rideId)
            .orElseThrow(() -> new IllegalArgumentException("Ride not found."));
        if (!ride.getDriver().getId().equals(driverId)) {
            throw new SecurityException("You can only edit your own rides.");
        }
        if (!RideState.of(ride).canEdit()) {
            throw new IllegalStateException("Rides in state " + ride.getStatus() + " cannot be edited.");
        }
        if (origin != null && !origin.isBlank()) ride.setOrigin(origin.trim());
        if (destination != null && !destination.isBlank()) ride.setDestination(destination.trim());
        if (departureTime != null) ride.setDepartureTime(departureTime);
        if (totalCost >= 0) ride.setTotalCost(totalCost);
        if (strategy != null) ride.setCostStrategy(strategy);
        ride.setNotes(notes == null ? "" : notes.trim());

        Ride saved = rideRepo.save(ride);
        notifyBookedPassengers(saved, "RIDE", "Ride Updated",
            "Driver updated details for " + saved.getOrigin() + " -> " + saved.getDestination());
        return saved;
    }

    /**
     * Transitions a ride to {@link RideStatus#ONGOING} and advances accepted bookings.
     *
     * @param rideId ride ID
     * @param driverId acting driver ID
     * @return updated ride
     */
    public Ride startRide(Long rideId, Long driverId) {
        Ride ride = loadOwnedRide(rideId, driverId);
        RideState.of(ride).start(ride);
        Ride saved = rideRepo.save(ride);

        for (Booking b : bookingRepo.findByRideId(rideId)) {
            if (b.getStatus() == BookingStatus.ACCEPTED) {
                BookingState.of(b).start(b);
                bookingRepo.save(b);
            }
        }
        notifyBookedPassengers(saved, "RIDE", "Ride Started",
            "Your ride " + saved.getOrigin() + " -> " + saved.getDestination() + " is now ONGOING.");
        return saved;
    }

    /**
     * Transitions an ongoing ride to {@link RideStatus#COMPLETED} and generates serialized receipts.
     *
     * @param rideId ride ID
     * @param driverId acting driver ID
     * @return completed ride
     */
    public Ride completeRide(Long rideId, Long driverId) {
        Ride ride = loadOwnedRide(rideId, driverId);
        RideState.of(ride).complete(ride);
        Ride saved = rideRepo.save(ride);

        for (Booking b : bookingRepo.findByRideId(rideId)) {
            if (b.getStatus() == BookingStatus.ONGOING || b.getStatus() == BookingStatus.ACCEPTED) {
                if (b.getStatus() == BookingStatus.ACCEPTED) {
                    BookingState.of(b).start(b);
                }
                BookingState.of(b).complete(b);
                Booking savedBooking = bookingRepo.save(b);
                TripReceipt receipt = new TripReceipt(
                    "RDO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                    savedBooking.getId(),
                    saved.getId(),
                    savedBooking.getPassenger().getName(),
                    saved.getDriver().getName(),
                    saved.getOrigin() + " -> " + saved.getDestination(),
                    savedBooking.getPickupPoint(),
                    savedBooking.getSeatsRequested(),
                    savedBooking.getFareShare(),
                    savedBooking.getCancellationFee(),
                    savedBooking.getStatus().getLabel(),
                    saved.getCostStrategy().getLabel(),
                    saved.getDepartureTime()
                );
                serializationStore.saveReceipt(receipt);
            }
        }

        notifyBookedPassengers(saved, "RIDE", "Ride Completed",
            "Trip completed! Receipts saved and you may now rate your driver.");
        return saved;
    }

    /**
     * Cancels a ride owned by the driver and notifies all affected riders.
     *
     * @param rideId ride ID
     * @param driverId acting driver ID
     * @return cancelled ride
     */
    public Ride cancelRide(Long rideId, Long driverId) {
        Ride ride = loadOwnedRide(rideId, driverId);
        RideState.of(ride).cancel(ride);
        Ride saved = rideRepo.save(ride);

        for (Booking b : bookingRepo.findByRideId(rideId)) {
            if (BookingState.of(b).canCancel()) {
                BookingState.of(b).cancel(b, 0.0); // No penalty to riders when driver cancels
                bookingRepo.save(b);
            }
        }
        notifyBookedPassengers(saved, "RIDE", "Ride Cancelled",
            "Driver cancelled " + saved.getOrigin() + " -> " + saved.getDestination() + ". No penalty charged.");
        return saved;
    }

    /**
     * Permanently deletes a ride (only allowed if completed, cancelled, or no confirmed bookings).
     *
     * @param rideId ride ID
     * @param actorId acting user ID
     * @param isAdmin true if actor is administrator
     */
    public void deleteRide(Long rideId, Long actorId, boolean isAdmin) {
        Ride ride = rideRepo.findById(rideId)
            .orElseThrow(() -> new IllegalArgumentException("Ride not found."));
        if (!isAdmin && !ride.getDriver().getId().equals(actorId)) {
            throw new SecurityException("You can only delete your own rides.");
        }
        rideRepo.deleteById(rideId);
    }

    /**
     * Searches open rides filtered by origin, destination, minimum seats, and max fare per seat.
     *
     * @param origin substring filter for origin
     * @param destination substring filter for destination
     * @param minSeats minimum available seats
     * @param maxFare maximum per-seat fare (0 or less disables filter)
     * @return matching open rides
     */
    public List<Ride> searchRides(String origin, String destination, int minSeats, double maxFare) {
        return rideRepo.searchOpenRides(origin, destination, minSeats, maxFare);
    }

    /**
     * Returns all rides offered by a specific driver.
     *
     * @param driverId driver user ID
     * @return driver's rides
     */
    public List<Ride> getRidesByDriver(Long driverId) {
        return rideRepo.findByDriverId(driverId);
    }

    /**
     * Returns all rides across the platform.
     *
     * @return all rides
     */
    public List<Ride> getAllRides() {
        return rideRepo.findAll();
    }

    /**
     * Fetches a ride by ID.
     *
     * @param rideId ride ID
     * @return optional ride
     */
    public Optional<Ride> getRideById(Long rideId) {
        return rideRepo.findById(rideId);
    }

    private Ride loadOwnedRide(Long rideId, Long driverId) {
        Ride ride = rideRepo.findById(rideId)
            .orElseThrow(() -> new IllegalArgumentException("Ride not found."));
        if (!ride.getDriver().getId().equals(driverId)) {
            throw new SecurityException("Only the ride's driver can perform this action.");
        }
        return ride;
    }

    private void notifyBookedPassengers(Ride ride, String category, String title, String message) {
        for (Booking b : bookingRepo.findByRideId(ride.getId())) {
            if (b.getStatus() != BookingStatus.REJECTED) {
                RideEventBus.getInstance().publish(RideEvent.now(
                    category, title, message, b.getPassenger().getId(), ride.getId()
                ));
            }
        }
    }
}
