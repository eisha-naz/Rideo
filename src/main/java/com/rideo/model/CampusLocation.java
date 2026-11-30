package com.rideo.model;

import jakarta.persistence.*;
import java.util.Objects;
import com.rideo.persistence.file.Identifiable;

/**
 * Represents an administrator-managed FAST-NUCES campus or popular pickup/drop-off hub.
 */
@Entity
@Table(name = "campus_locations")
public class CampusLocation implements Identifiable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, length = 30)
    private String zoneCode;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false)
    private double distanceFromMainKm;

    @Column(nullable = false)
    private boolean active = true;

    /** Default constructor required by JPA/Hibernate. */
    public CampusLocation() {
    }

    /**
     * Constructs a campus or neighborhood hub location.
     *
     * @param name location display name
     * @param zoneCode short zone tag
     * @param city city name
     * @param distanceFromMainKm approximate distance in kilometers
     */
    public CampusLocation(String name, String zoneCode, String city, double distanceFromMainKm) {
        this.name = name;
        this.zoneCode = zoneCode;
        this.city = city;
        this.distanceFromMainKm = distanceFromMainKm;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getZoneCode() { return zoneCode; }
    public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public double getDistanceFromMainKm() { return distanceFromMainKm; }
    public void setDistanceFromMainKm(double distanceFromMainKm) { this.distanceFromMainKm = distanceFromMainKm; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CampusLocation that)) return false;
        return id != null ? Objects.equals(id, that.id) : Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id != null ? id : name);
    }

    @Override
    public String toString() {
        return name + " (" + zoneCode + ")";
    }
}
