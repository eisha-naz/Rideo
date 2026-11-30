package com.rideo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;
import com.rideo.persistence.file.Identifiable;

/**
 * Represents a vehicle registered by a Driver for campus carpooling.
 */
@Entity
@Table(name = "vehicles")
public class Vehicle implements Identifiable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 60)
    private String make;

    @Column(nullable = false, length = 60)
    private String model;

    @Column(nullable = false, unique = true, length = 30)
    private String plateNumber;

    @Column(nullable = false, length = 40)
    private String color;

    @Column(nullable = false)
    private int seatCapacity;

    @Column(nullable = false)
    private boolean airConditioned = true;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Default constructor required by JPA/Hibernate. */
    public Vehicle() {
    }

    /**
     * Constructs a new vehicle belonging to a driver.
     *
     * @param owner owning driver
     * @param make manufacturer make (e.g., Honda)
     * @param model model name (e.g., Civic)
     * @param plateNumber registration plate
     * @param color exterior color
     * @param seatCapacity passenger seats available (excluding driver)
     * @param airConditioned whether AC is available
     */
    public Vehicle(User owner, String make, String model, String plateNumber,
                   String color, int seatCapacity, boolean airConditioned) {
        this.owner = owner;
        this.make = make;
        this.model = model;
        this.plateNumber = plateNumber;
        this.color = color;
        this.seatCapacity = seatCapacity;
        this.airConditioned = airConditioned;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }

    public String getMake() { return make; }
    public void setMake(String make) { this.make = make; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getPlateNumber() { return plateNumber; }
    public void setPlateNumber(String plateNumber) { this.plateNumber = plateNumber; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public int getSeatCapacity() { return seatCapacity; }
    public void setSeatCapacity(int seatCapacity) { this.seatCapacity = seatCapacity; }

    public boolean isAirConditioned() { return airConditioned; }
    public void setAirConditioned(boolean airConditioned) { this.airConditioned = airConditioned; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /**
     * Returns a formatted summary of the vehicle for UI selectors.
     *
     * @return concise vehicle summary
     */
    public String getDisplayTitle() {
        return make + " " + model + " (" + color + ") • " + plateNumber;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vehicle v)) return false;
        return id != null ? Objects.equals(id, v.id) : Objects.equals(plateNumber, v.plateNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id != null ? id : plateNumber);
    }

    @Override
    public String toString() {
        return getDisplayTitle();
    }
}
