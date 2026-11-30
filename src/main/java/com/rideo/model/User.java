package com.rideo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;
import com.rideo.persistence.file.Identifiable;

/**
 * Represents a registered FAST-NUCES user (Student/Faculty, Driver, or Administrator).
 */
@Entity
@Table(name = "users")
public class User implements Identifiable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false, length = 255)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(length = 40)
    private String phone;

    @Column(length = 80)
    private String department;

    @Column(length = 80)
    private String campus;

    @Column(nullable = false)
    private double ratingAverage = 5.0;

    @Column(nullable = false)
    private int ratingCount = 0;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Default constructor required by JPA/Hibernate. */
    public User() {
    }

    /**
     * Constructs a new user account with core identity details.
     *
     * @param name full display name
     * @param email FAST-NUCES institutional email address
     * @param password hashed or stored credential string
     * @param role assigned platform role
     */
    public User(String name, String email, String password, Role role) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.campus = "FAST Lahore";
        this.department = "Computer Science";
        this.phone = "+92-300-0000000";
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getCampus() { return campus; }
    public void setCampus(String campus) { this.campus = campus; }

    public double getRatingAverage() { return ratingAverage; }
    public void setRatingAverage(double ratingAverage) { this.ratingAverage = ratingAverage; }

    public int getRatingCount() { return ratingCount; }
    public void setRatingCount(int ratingCount) { this.ratingCount = ratingCount; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /**
     * Incorporates a new rating value into the user's running trust average.
     *
     * @param stars score between 1 and 5
     */
    public void applyNewRating(int stars) {
        double total = (this.ratingCount == 0) ? 0.0 : (this.ratingAverage * this.ratingCount);
        this.ratingCount += 1;
        this.ratingAverage = Math.round(((total + stars) / this.ratingCount) * 100.0) / 100.0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User user)) return false;
        return id != null ? Objects.equals(id, user.id) : Objects.equals(email, user.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id != null ? id : email);
    }

    @Override
    public String toString() {
        return name + " (" + role + ")";
    }
}
