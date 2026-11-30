package com.rideo.model;

/**
 * Defines the user roles supported across the Rideo campus ride-sharing platform.
 */
public enum Role {
    /** FAST-NUCES student or faculty member who searches and books rides. */
    RIDER("Student / Faculty"),
    /** Verified vehicle owner who publishes rides and can also book other rides. */
    DRIVER("Driver"),
    /** Platform administrator managing users, locations, policies, and disputes. */
    ADMIN("Administrator");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    /**
     * Returns the human-readable display label for this role.
     *
     * @return formatted role label
     */
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
