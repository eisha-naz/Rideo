package com.rideo.persistence.repo.impl.file;

import com.rideo.model.Vehicle;
import com.rideo.persistence.file.FileStore;
import com.rideo.persistence.repo.VehicleRepository;
import java.util.List;
import java.util.Optional;

/**
 * File-based implementation of {@link VehicleRepository}. Uses Java serialization
 * instead of SQL/Hibernate — no database required.
 */
public class FileVehicleRepository implements VehicleRepository {

    @Override
    public Vehicle save(Vehicle vehicle) {
        if (vehicle.getId() == null) {
            vehicle.setId(FileStore.nextId(Vehicle.class));
        }
        FileStore.save(Vehicle.class, vehicle);
        return vehicle;
    }

    @Override
    public Optional<Vehicle> findById(Long id) {
        return FileStore.findById(Vehicle.class, id);
    }

    @Override
    public List<Vehicle> findByOwnerId(Long ownerId) {
        return FileStore.findAll(Vehicle.class).stream()
                .filter(v -> v.getOwner() != null && v.getOwner().getId() != null
                        && v.getOwner().getId().equals(ownerId))
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        FileStore.deleteById(Vehicle.class, id);
    }
}