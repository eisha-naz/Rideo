package com.rideo.persistence.repo;

import com.rideo.model.Booking;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for passenger {@link Booking} records.
 */
public interface BookingRepository {
    Booking save(Booking booking);
    Optional<Booking> findById(Long id);
    List<Booking> findByRideId(Long rideId);
    List<Booking> findByPassengerId(Long passengerId);
    List<Booking> findPendingForDriver(Long driverId);
    List<Booking> findAll();
}
