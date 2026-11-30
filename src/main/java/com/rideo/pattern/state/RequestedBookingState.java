package com.rideo.pattern.state;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;

/**
 * Pending seat request state; driver can accept or reject, passenger can cancel.
 */
public final class RequestedBookingState implements BookingState {

    /** Shared stateless instance. */
    public static final RequestedBookingState INSTANCE = new RequestedBookingState();

    private RequestedBookingState() {}

    @Override
    public BookingStatus status() {
        return BookingStatus.REQUESTED;
    }

    @Override
    public void accept(Booking booking) {
        booking.setStatus(BookingStatus.ACCEPTED);
    }

    @Override
    public void reject(Booking booking) {
        booking.setStatus(BookingStatus.REJECTED);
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
