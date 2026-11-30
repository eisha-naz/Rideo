package com.rideo.pattern.state;

import com.rideo.model.RideStatus;

/**
 * Terminal state representing a cancelled ride.
 */
public final class CancelledRideState implements RideState {

    /** Shared stateless instance. */
    public static final CancelledRideState INSTANCE = new CancelledRideState();

    private CancelledRideState() {}

    @Override
    public RideStatus status() {
        return RideStatus.CANCELLED;
    }
}
