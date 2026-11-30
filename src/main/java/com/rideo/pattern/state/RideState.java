package com.rideo.pattern.state;

import com.rideo.model.Ride;
import com.rideo.model.RideStatus;

/**
 * State pattern contract governing allowed lifecycle actions for a {@link Ride}.
 */
public interface RideState {

    /**
     * Returns the enum status represented by this state.
     *
     * @return ride status
     */
    RideStatus status();

    /**
     * Checks whether passengers may request seats in the current stage.
     *
     * @return true if seat requests are permitted
     */
    default boolean canAcceptBookings() {
        return false;
    }

    /**
     * Checks whether the driver can edit ride details in the current stage.
     *
     * @return true if editing is permitted
     */
    default boolean canEdit() {
        return false;
    }

    /**
     * Transitions the ride to {@link RideStatus#ACCEPTED} when bookings are confirmed.
     *
     * @param ride target ride
     */
    default void confirm(Ride ride) {
        throw new IllegalStateException("Cannot confirm ride from state " + status());
    }

    /**
     * Transitions the ride to {@link RideStatus#ONGOING} when the trip begins.
     *
     * @param ride target ride
     */
    default void start(Ride ride) {
        throw new IllegalStateException("Cannot start ride from state " + status());
    }

    /**
     * Transitions the ride to {@link RideStatus#COMPLETED} when the trip finishes.
     *
     * @param ride target ride
     */
    default void complete(Ride ride) {
        throw new IllegalStateException("Cannot complete ride from state " + status());
    }

    /**
     * Transitions the ride to {@link RideStatus#CANCELLED}.
     *
     * @param ride target ride
     */
    default void cancel(Ride ride) {
        throw new IllegalStateException("Cannot cancel ride from state " + status());
    }

    /**
     * Resolves the concrete {@link RideState} handler for the given ride.
     *
     * @param ride ride entity
     * @return state object for {@code ride.getStatus()}
     */
    static RideState of(Ride ride) {
        return of(ride.getStatus());
    }

    /**
     * Resolves the concrete {@link RideState} handler for a {@link RideStatus}.
     *
     * @param status ride status
     * @return matching state instance
     */
    static RideState of(RideStatus status) {
        return switch (status) {
            case REQUESTED -> RequestedRideState.INSTANCE;
            case ACCEPTED -> AcceptedRideState.INSTANCE;
            case ONGOING -> OngoingRideState.INSTANCE;
            case COMPLETED -> CompletedRideState.INSTANCE;
            case CANCELLED -> CancelledRideState.INSTANCE;
        };
    }
}
