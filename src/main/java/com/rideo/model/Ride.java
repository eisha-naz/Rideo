package com.rideo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;
import com.rideo.persistence.file.Identifiable;

/**
 * Represents a shared ride offered by a driver between campus and city locations.
 */
@Entity
@Table(name = "rides")
public class Ride implements Identifiable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "driver_id", nullable = false)
    private User driver;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @Column(nullable = false, length = 120)
    private String origin;

    @Column(nullable = false, length = 120)
    private String destination;

    @Column(nullable = false)
    private LocalDateTime departureTime;

    @Column(nullable = false)
    private int totalSeats;

    @Column(nullable = false)
    private int availableSeats;

    @Column(nullable = false)
    private double totalCost;

    @Column(nullable = false)
    private double routeDistanceKm = 15.0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CostStrategyType costStrategy = CostStrategyType.EQUAL_SPLIT;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RideStatus status = RideStatus.REQUESTED;

    @Column(length = 400)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Default constructor required by JPA/Hibernate. */
    public Ride() {
    }

    /**
     * Constructs a published ride with initial open status.
     *
     * @param driver publishing driver
     * @param vehicle vehicle assigned to the ride
     * @param origin starting location
     * @param destination target campus or drop-off hub
     * @param departureTime scheduled departure timestamp
     * @param totalSeats passenger seats offered
     * @param totalCost total trip fuel/toll cost in PKR
     * @param routeDistanceKm estimated route distance in km
     * @param costStrategy cost sharing strategy
     * @param notes pickup instructions or ride notes
     */
    public Ride(User driver, Vehicle vehicle, String origin, String destination,
                LocalDateTime departureTime, int totalSeats, double totalCost,
                double routeDistanceKm, CostStrategyType costStrategy, String notes) {
        this.driver = driver;
        this.vehicle = vehicle;
        this.origin = origin;
        this.destination = destination;
        this.departureTime = departureTime;
        this.totalSeats = totalSeats;
        this.availableSeats = totalSeats;
        this.totalCost = totalCost;
        this.routeDistanceKm = routeDistanceKm;
        this.costStrategy = costStrategy != null ? costStrategy : CostStrategyType.EQUAL_SPLIT;
        this.notes = notes;
        this.status = RideStatus.REQUESTED;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getDriver() { return driver; }
    public void setDriver(User driver) { this.driver = driver; }

    public Vehicle getVehicle() { return vehicle; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }

    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }

    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }

    public LocalDateTime getDepartureTime() { return departureTime; }
    public void setDepartureTime(LocalDateTime departureTime) { this.departureTime = departureTime; }

    public int getTotalSeats() { return totalSeats; }
    public void setTotalSeats(int totalSeats) { this.totalSeats = totalSeats; }

    public int getAvailableSeats() { return availableSeats; }
    public void setAvailableSeats(int availableSeats) { this.availableSeats = availableSeats; }

    public double getTotalCost() { return totalCost; }
    public void setTotalCost(double totalCost) { this.totalCost = totalCost; }

    public double getRouteDistanceKm() { return routeDistanceKm; }
    public void setRouteDistanceKm(double routeDistanceKm) { this.routeDistanceKm = routeDistanceKm; }

    public CostStrategyType getCostStrategy() { return costStrategy; }
    public void setCostStrategy(CostStrategyType costStrategy) { this.costStrategy = costStrategy; }

    public RideStatus getStatus() { return status; }
    public void setStatus(RideStatus status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /**
     * Computes occupied seats on this ride.
     *
     * @return number of reserved seats
     */
    public int getReservedSeats() {
        return Math.max(0, totalSeats - availableSeats);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Ride ride)) return false;
        return Objects.equals(id, ride.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
