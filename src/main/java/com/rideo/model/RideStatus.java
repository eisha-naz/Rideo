package com.rideo.model;

/**
 * Represents the lifecycle stages of a published ride.
 */
public enum RideStatus {
    /** Ride is published and awaiting or accepting seat requests. */
    REQUESTED("Open / Scheduled"),
    /** Ride has confirmed passengers and is ready for departure. */
    ACCEPTED("Confirmed"),
    /** Ride is currently en route. */
    ONGOING("Ongoing"),
    /** Ride reached its destination and fares are finalized. */
    COMPLETED("Completed"),
    /** Ride was cancelled before completion. */
    CANCELLED("Cancelled");

    private final String label;

    RideStatus(String label) {
        this.label = label;
    }

    /**
     * Returns the display label for this ride status.
     *
     * @return status label
     */
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
