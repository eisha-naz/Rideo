package com.rideo.pattern.state;

import com.rideo.model.RideStatus;

/**
 * Terminal state representing a successfully completed ride.
 */
public final class CompletedRideState implements RideState {

    /** Shared stateless instance. */
    public static final CompletedRideState INSTANCE = new CompletedRideState();

    private CompletedRideState() {}

    @Override
    public RideStatus status() {
        return RideStatus.COMPLETED;
    }
}
