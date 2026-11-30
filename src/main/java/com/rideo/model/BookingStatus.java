package com.rideo.model;

/**
 * Represents the lifecycle stages of a passenger seat booking.
 */
public enum BookingStatus {
    /** Seat request submitted by a rider, awaiting driver decision. */
    REQUESTED("Requested"),
    /** Seat request approved by the driver and seats reserved. */
    ACCEPTED("Accepted"),
    /** Ride is currently in progress for this booking. */
    ONGOING("Ongoing"),
    /** Ride completed successfully for this booking. */
    COMPLETED("Completed"),
    /** Booking cancelled by passenger or driver. */
    CANCELLED("Cancelled"),
    /** Seat request declined by the driver. */
    REJECTED("Rejected");

    private final String label;

    BookingStatus(String label) {
        this.label = label;
    }

    /**
     * Returns the display label for this booking status.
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
