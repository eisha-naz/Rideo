package com.rideo.service;

import com.rideo.model.User;
import com.rideo.model.Vehicle;
import com.rideo.persistence.repo.VehicleRepository;
import java.util.List;

/**
 * Manages driver vehicles (creation, updates, removal, and lookup).
 */
public class VehicleService {

    private final VehicleRepository vehicleRepo;

    /**
     * Constructs a {@link VehicleService}.
     *
     * @param vehicleRepo vehicle persistence repository
     */
    public VehicleService(VehicleRepository vehicleRepo) {
        this.vehicleRepo = vehicleRepo;
    }

    /**
     * Registers a new vehicle for a driver.
     *
     * @param owner owning driver
     * @param make vehicle manufacturer
     * @param model vehicle model
     * @param plateNumber license plate
     * @param color exterior color
     * @param seatCapacity passenger seat capacity (1-7)
     * @param airConditioned AC availability
     * @return saved vehicle
     */
    public Vehicle addVehicle(User owner, String make, String model, String plateNumber,
                              String color, int seatCapacity, boolean airConditioned) {
        validateVehicleFields(make, model, plateNumber, color, seatCapacity);
        Vehicle vehicle = new Vehicle(owner, make.trim(), model.trim(),
            plateNumber.trim().toUpperCase(), color.trim(), seatCapacity, airConditioned);
        return vehicleRepo.save(vehicle);
    }

    /**
     * Updates an existing vehicle owned by the driver.
     *
     * @param vehicleId target vehicle ID
     * @param ownerId acting owner ID
     * @param make manufacturer
     * @param model model
     * @param plateNumber plate number
     * @param color color
     * @param seatCapacity passenger capacity
     * @param airConditioned AC flag
     * @return updated vehicle
     */
    public Vehicle updateVehicle(Long vehicleId, Long ownerId, String make, String model,
                                 String plateNumber, String color, int seatCapacity, boolean airConditioned) {
        validateVehicleFields(make, model, plateNumber, color, seatCapacity);
        Vehicle existing = vehicleRepo.findById(vehicleId)
            .orElseThrow(() -> new IllegalArgumentException("Vehicle not found."));
        if (!existing.getOwner().getId().equals(ownerId)) {
            throw new SecurityException("You can only edit your own vehicles.");
        }
        existing.setMake(make.trim());
        existing.setModel(model.trim());
        existing.setPlateNumber(plateNumber.trim().toUpperCase());
        existing.setColor(color.trim());
        existing.setSeatCapacity(seatCapacity);
        existing.setAirConditioned(airConditioned);
        return vehicleRepo.save(existing);
    }

    /**
     * Deletes a vehicle belonging to the specified owner.
     *
     * @param vehicleId vehicle ID
     * @param ownerId acting owner ID
     */
    public void removeVehicle(Long vehicleId, Long ownerId) {
        Vehicle existing = vehicleRepo.findById(vehicleId)
            .orElseThrow(() -> new IllegalArgumentException("Vehicle not found."));
        if (!existing.getOwner().getId().equals(ownerId)) {
            throw new SecurityException("You can only remove your own vehicles.");
        }
        vehicleRepo.deleteById(vehicleId);
    }

    /**
     * Lists all vehicles registered by a driver.
     *
     * @param ownerId driver user ID
     * @return list of vehicles
     */
    public List<Vehicle> getVehiclesForDriver(Long ownerId) {
        return vehicleRepo.findByOwnerId(ownerId);
    }

    private void validateVehicleFields(String make, String model, String plate, String color, int seats) {
        if (make == null || make.isBlank() || model == null || model.isBlank()) {
            throw new IllegalArgumentException("Vehicle make and model are required.");
        }
        if (plate == null || plate.isBlank()) {
            throw new IllegalArgumentException("License plate number is required.");
        }
        if (color == null || color.isBlank()) {
            throw new IllegalArgumentException("Vehicle color is required.");
        }
        if (seats < 1 || seats > 7) {
            throw new IllegalArgumentException("Passenger seat capacity must be between 1 and 7.");
        }
    }
}
