package com.rideo.pattern.state;

import com.rideo.model.Ride;
import com.rideo.model.RideStatus;

/**
 * Active en-route ride state where the only valid forward transition is completion.
 */
public final class OngoingRideState implements RideState {

    /** Shared stateless instance. */
    public static final OngoingRideState INSTANCE = new OngoingRideState();

    private OngoingRideState() {}

    @Override
    public RideStatus status() {
        return RideStatus.ONGOING;
    }

    @Override
    public void complete(Ride ride) {
        ride.setStatus(RideStatus.COMPLETED);
    }

    @Override
    public void cancel(Ride ride) {
        ride.setStatus(RideStatus.CANCELLED);
    }
}
