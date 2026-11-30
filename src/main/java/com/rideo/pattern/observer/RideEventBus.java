package com.rideo.pattern.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Thread-safe Observer subject dispatching booking, ride, comment, and dispute events.
 */
public final class RideEventBus {

    private static final RideEventBus INSTANCE = new RideEventBus();
    private final List<RideObserver> observers = new CopyOnWriteArrayList<>();

    private RideEventBus() {
    }

    /**
     * Returns the shared global event bus instance.
     *
     * @return event bus singleton
     */
    public static RideEventBus getInstance() {
        return INSTANCE;
    }

    /**
     * Registers an observer to receive domain events.
     *
     * @param observer listener to subscribe
     */
    public void subscribe(RideObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    /**
     * Unregisters an observer from future notifications.
     *
     * @param observer listener to remove
     */
    public void unsubscribe(RideObserver observer) {
        observers.remove(observer);
    }

    /**
     * Removes all registered observers (useful in test isolation).
     */
    public void clearObservers() {
        observers.clear();
    }

    /**
     * Publishes an event to all subscribed observers.
     *
     * @param event event payload to broadcast
     */
    public void publish(RideEvent event) {
        if (event == null) {
            return;
        }
        for (RideObserver observer : observers) {
            observer.onRideEvent(event);
        }
    }
}
