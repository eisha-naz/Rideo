package com.rideo.persistence.repo;

import com.rideo.model.Vehicle;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for driver {@link Vehicle} records.
 */
public interface VehicleRepository {
    Vehicle save(Vehicle vehicle);
    Optional<Vehicle> findById(Long id);
    List<Vehicle> findByOwnerId(Long ownerId);
    void deleteById(Long id);
}
