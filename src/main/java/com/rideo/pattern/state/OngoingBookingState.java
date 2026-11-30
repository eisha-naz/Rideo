package com.rideo.pattern.state;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;

/**
 * In-progress booking state while the ride is en route.
 */
public final class OngoingBookingState implements BookingState {

    /** Shared stateless instance. */
    public static final OngoingBookingState INSTANCE = new OngoingBookingState();

    private OngoingBookingState() {}

    @Override
    public BookingStatus status() {
        return BookingStatus.ONGOING;
    }

    @Override
    public void complete(Booking booking) {
        booking.setStatus(BookingStatus.COMPLETED);
    }

    @Override
    public void cancel(Booking booking, double fee) {
        booking.setCancellationFee(fee);
        booking.setStatus(BookingStatus.CANCELLED);
    }
}
