package com.rideo.pattern.state;

import com.rideo.model.BookingStatus;

/**
 * Terminal state representing a cancelled booking.
 */
public final class CancelledBookingState implements BookingState {

    /** Shared stateless instance. */
    public static final CancelledBookingState INSTANCE = new CancelledBookingState();

    private CancelledBookingState() {}

    @Override
    public BookingStatus status() {
        return BookingStatus.CANCELLED;
    }
}
