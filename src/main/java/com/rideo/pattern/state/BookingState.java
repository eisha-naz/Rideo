package com.rideo.pattern.state;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;

/**
 * State pattern contract governing lifecycle transitions for a passenger {@link Booking}.
 */
public interface BookingState {

    /**
     * Returns the {@link BookingStatus} represented by this state.
     *
     * @return booking status
     */
    BookingStatus status();

    /**
     * Approves a pending seat request.
     *
     * @param booking target booking
     */
    default void accept(Booking booking) {
        throw new IllegalStateException("Cannot accept booking from state " + status());
    }

    /**
     * Declines a pending seat request.
     *
     * @param booking target booking
     */
    default void reject(Booking booking) {
        throw new IllegalStateException("Cannot reject booking from state " + status());
    }

    /**
     * Marks an accepted booking as ongoing when the ride departs.
     *
     * @param booking target booking
     */
    default void start(Booking booking) {
        throw new IllegalStateException("Cannot start booking from state " + status());
    }

    /**
     * Marks an ongoing booking as completed upon arrival.
     *
     * @param booking target booking
     */
    default void complete(Booking booking) {
        throw new IllegalStateException("Cannot complete booking from state " + status());
    }

    /**
     * Cancels a booking and records any policy cancellation fee.
     *
     * @param booking target booking
     * @param fee computed cancellation fee
     */
    default void cancel(Booking booking, double fee) {
        throw new IllegalStateException("Cannot cancel booking from state " + status());
    }

    /**
     * Indicates whether the booking can be cancelled at this stage.
     *
     * @return true if cancellation is permitted
     */
    default boolean canCancel() {
        return false;
    }

    /**
     * Resolves the state handler for the given booking.
     *
     * @param booking booking entity
     * @return state handler
     */
    static BookingState of(Booking booking) {
        return of(booking.getStatus());
    }

    /**
     * Resolves the state handler for the given {@link BookingStatus}.
     *
     * @param status booking status
     * @return concrete state instance
     */
    static BookingState of(BookingStatus status) {
        return switch (status) {
            case REQUESTED -> RequestedBookingState.INSTANCE;
            case ACCEPTED -> AcceptedBookingState.INSTANCE;
            case ONGOING -> OngoingBookingState.INSTANCE;
            case COMPLETED -> CompletedBookingState.INSTANCE;
            case CANCELLED -> CancelledBookingState.INSTANCE;
            case REJECTED -> RejectedBookingState.INSTANCE;
        };
    }
}
