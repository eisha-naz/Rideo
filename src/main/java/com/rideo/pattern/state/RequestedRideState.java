package com.rideo.pattern.state;

import com.rideo.model.Ride;
import com.rideo.model.RideStatus;

/**
 * Initial open ride state where seat requests and edits are allowed.
 */
public final class RequestedRideState implements RideState {

    /** Shared stateless instance. */
    public static final RequestedRideState INSTANCE = new RequestedRideState();

    private RequestedRideState() {}

    @Override
    public RideStatus status() {
        return RideStatus.REQUESTED;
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
        ride.setStatus(RideStatus.ACCEPTED);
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
