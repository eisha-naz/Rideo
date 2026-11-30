package com.rideo.pattern.factory;

import com.rideo.model.CostStrategyType;
import com.rideo.model.Ride;
import com.rideo.model.RideStatus;
import com.rideo.model.Role;
import com.rideo.model.User;
import com.rideo.model.Vehicle;
import java.time.LocalDateTime;

/**
 * Factory pattern implementation centralizing creation and validation of Users and Rides.
 */
public final class EntityFactory {

    private EntityFactory() {
    }

    /**
     * Creates a role-configured {@link User} instance with appropriate defaults.
     *
     * @param name full name
     * @param email institutional email
     * @param password account password
     * @param role assigned role
     * @param campus campus name
     * @param department academic department or office
     * @param phone contact number
     * @return newly constructed {@link User}
     */
    public static User createUser(String name, String email, String password, Role role,
                                  String campus, String department, String phone) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("User name must not be empty.");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email must not be empty.");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        Role resolvedRole = role != null ? role : Role.RIDER;
        User user = new User(name.trim(), email.trim().toLowerCase(), password, resolvedRole);
        if (campus != null && !campus.isBlank()) {
            user.setCampus(campus.trim());
        }
        if (department != null && !department.isBlank()) {
            user.setDepartment(department.trim());
        } else {
            user.setDepartment(switch (resolvedRole) {
                case ADMIN -> "Campus Transport Office";
                case DRIVER -> "Student Commuter";
                case RIDER -> "FAST-NUCES Member";
            });
        }
        if (phone != null && !phone.isBlank()) {
            user.setPhone(phone.trim());
        }
        return user;
    }

    /**
     * Creates a newly published {@link Ride} initialized in {@link RideStatus#REQUESTED} state.
     *
     * @param driver ride driver (must have {@link Role#DRIVER} or {@link Role#ADMIN})
     * @param vehicle assigned vehicle
     * @param origin starting hub
     * @param destination destination hub
     * @param departureTime scheduled departure timestamp
     * @param seatsOffered number of passenger seats offered
     * @param totalCost total fuel/toll cost in PKR
     * @param routeDistanceKm estimated route distance in km
     * @param costStrategy selected cost-sharing strategy
     * @param notes optional ride instructions
     * @return newly constructed {@link Ride}
     */
    public static Ride createRide(User driver, Vehicle vehicle, String origin, String destination,
                                  LocalDateTime departureTime, int seatsOffered, double totalCost,
                                  double routeDistanceKm, CostStrategyType costStrategy, String notes) {
        if (driver == null) {
            throw new IllegalArgumentException("Driver is required.");
        }
        if (driver.getRole() != Role.DRIVER && driver.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Only drivers can publish rides.");
        }
        if (vehicle == null) {
            throw new IllegalArgumentException("A registered vehicle is required to publish a ride.");
        }
        if (origin == null || origin.isBlank() || destination == null || destination.isBlank()) {
            throw new IllegalArgumentException("Origin and destination are required.");
        }
        if (origin.trim().equalsIgnoreCase(destination.trim())) {
            throw new IllegalArgumentException("Origin and destination must be different.");
        }
        if (seatsOffered < 1 || seatsOffered > vehicle.getSeatCapacity()) {
            throw new IllegalArgumentException("Seats offered must be between 1 and vehicle capacity ("
                + vehicle.getSeatCapacity() + ").");
        }
        if (totalCost < 0) {
            throw new IllegalArgumentException("Total cost cannot be negative.");
        }
        Ride ride = new Ride(
            driver,
            vehicle,
            origin.trim(),
            destination.trim(),
            departureTime != null ? departureTime : LocalDateTime.now().plusHours(2),
            seatsOffered,
            totalCost,
            routeDistanceKm > 0 ? routeDistanceKm : 15.0,
            costStrategy != null ? costStrategy : CostStrategyType.EQUAL_SPLIT,
            notes == null ? "" : notes.trim()
        );
        ride.setStatus(RideStatus.REQUESTED);
        return ride;
    }
}
