package com.rideo.persistence.repo;

import com.rideo.model.Ride;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for {@link Ride} listings.
 */
public interface RideRepository {
    Ride save(Ride ride);
    Optional<Ride> findById(Long id);
    List<Ride> findAll();
    List<Ride> findByDriverId(Long driverId);
    List<Ride> searchOpenRides(String originFilter, String destinationFilter, int minSeats, double maxFare);
    void deleteById(Long id);
}
