package com.rideo.pattern.state;

import com.rideo.model.Ride;
import com.rideo.model.RideStatus;

/**
 * Confirmed ride state with accepted passengers, ready to start or still accepting remaining seats.
 */
public final class AcceptedRideState implements RideState {

    /** Shared stateless instance. */
    public static final AcceptedRideState INSTANCE = new AcceptedRideState();

    private AcceptedRideState() {}

    @Override
    public RideStatus status() {
        return RideStatus.ACCEPTED;
    }

    @Override
    public boolean canAcceptBookings() {
        return true;
    }

    @Override
    public boolean canEdit() {
        return true;
    }

    @Override
    public void confirm(Ride ride) {
        // Already confirmed
    }

    @Override
    public void start(Ride ride) {
        ride.setStatus(RideStatus.ONGOING);
    }

    @Override
    public void cancel(Ride ride) {
        ride.setStatus(RideStatus.CANCELLED);
    }
}
