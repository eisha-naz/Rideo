package com.rideo.pattern.state;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;

/**
 * Confirmed booking state; transitions to ongoing on ride start or cancelled with policy fee.
 */
public final class AcceptedBookingState implements BookingState {

    /** Shared stateless instance. */
    public static final AcceptedBookingState INSTANCE = new AcceptedBookingState();

    private AcceptedBookingState() {}

    @Override
    public BookingStatus status() {
        return BookingStatus.ACCEPTED;
    }

    @Override
    public void start(Booking booking) {
        booking.setStatus(BookingStatus.ONGOING);
    }

    @Override
    public void cancel(Booking booking, double fee) {
        booking.setCancellationFee(fee);
        booking.setStatus(BookingStatus.CANCELLED);
    }

    @Override
    public boolean canCancel() {
        return true;
    }
}
