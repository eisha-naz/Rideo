package com.rideo.persistence.repo.impl.file;

import com.rideo.model.Ride;
import com.rideo.persistence.file.FileStore;
import com.rideo.persistence.repo.RideRepository;
import java.util.List;
import java.util.Optional;

/**
 * File-based implementation of {@link RideRepository}. Uses Java serialization
 * instead of SQL/Hibernate — no database required.
 */
public class FileRideRepository implements RideRepository {

    @Override
    public Ride save(Ride ride) {
        if (ride.getId() == null) {
            ride.setId(FileStore.nextId(Ride.class));
        }
        FileStore.save(Ride.class, ride);
        return ride;
    }

    @Override
    public Optional<Ride> findById(Long id) {
        return FileStore.findById(Ride.class, id);
    }

    @Override
    public List<Ride> findAll() {
        return FileStore.findAll(Ride.class);
    }

    @Override
    public List<Ride> findByDriverId(Long driverId) {
        return FileStore.findAll(Ride.class).stream()
                .filter(r -> r.getDriver() != null && r.getDriver().getId() != null
                        && r.getDriver().getId().equals(driverId))
                .toList();
    }

    @Override
    public List<Ride> searchOpenRides(String originFilter, String destinationFilter, int minSeats, double maxFare) {
        return FileStore.findAll(Ride.class).stream()
                .filter(r -> "REQUESTED".equals(String.valueOf(r.getStatus()))
                        || "ACCEPTED".equals(String.valueOf(r.getStatus())))
                .filter(r -> originFilter == null || originFilter.isBlank()
                        || r.getOrigin().toLowerCase().contains(originFilter.toLowerCase()))
                .filter(r -> destinationFilter == null || destinationFilter.isBlank()
                        || r.getDestination().toLowerCase().contains(destinationFilter.toLowerCase()))
                .filter(r -> r.getAvailableSeats() >= minSeats)
                .filter(r -> r.getTotalCost() <= maxFare)
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        FileStore.deleteById(Ride.class, id);
    }
}