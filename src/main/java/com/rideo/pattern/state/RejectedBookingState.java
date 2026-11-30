package com.rideo.pattern.state;

import com.rideo.model.BookingStatus;

/**
 * Terminal state representing a seat request rejected by the driver.
 */
public final class RejectedBookingState implements BookingState {

    /** Shared stateless instance. */
    public static final RejectedBookingState INSTANCE = new RejectedBookingState();

    private RejectedBookingState() {}

    @Override
    public BookingStatus status() {
        return BookingStatus.REJECTED;
    }
}
