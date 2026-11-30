package com.rideo.pattern.state;

import com.rideo.model.BookingStatus;

/**
 * Terminal state representing a completed booking eligible for reviews and receipts.
 */
public final class CompletedBookingState implements BookingState {

    /** Shared stateless instance. */
    public static final CompletedBookingState INSTANCE = new CompletedBookingState();

    private CompletedBookingState() {}

    @Override
    public BookingStatus status() {
        return BookingStatus.COMPLETED;
    }
}
