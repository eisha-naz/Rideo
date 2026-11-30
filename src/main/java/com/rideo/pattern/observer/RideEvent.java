package com.rideo.pattern.observer;

import java.time.LocalDateTime;

/**
 * Immutable domain notification payload emitted by {@link RideEventBus}.
 *
 * @param category event category (BOOKING, RIDE, COMMENT, DISPUTE)
 * @param title short event heading
 * @param message detailed notification text
 * @param targetUserId recipient user ID (or null for broadcast)
 * @param rideId associated ride ID (optional)
 * @param timestamp creation time
 */
public record RideEvent(
    String category,
    String title,
    String message,
    Long targetUserId,
    Long rideId,
    LocalDateTime timestamp
) {
    /**
     * Convenience factory constructing an event stamped with the current time.
     *
     * @param category event category
     * @param title heading
     * @param message description
     * @param targetUserId recipient ID
     * @param rideId related ride ID
     * @return new {@link RideEvent}
     */
    public static RideEvent now(String category, String title, String message,
                                Long targetUserId, Long rideId) {
        return new RideEvent(category, title, message, targetUserId, rideId, LocalDateTime.now());
    }
}
