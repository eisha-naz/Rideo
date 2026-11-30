package com.rideo.pattern.observer;

/**
 * Observer pattern listener notified whenever a ride, booking, or comment event occurs.
 */
@FunctionalInterface
public interface RideObserver {

    /**
     * Handles an emitted domain event.
     *
     * @param event event payload
     */
    void onRideEvent(RideEvent event);
}
