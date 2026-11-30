package com.rideo.pattern.strategy;

import com.rideo.model.Booking;
import com.rideo.model.Ride;
import java.util.List;
import java.util.Map;

/**
 * Strategy pattern interface for calculating how a ride's travel cost is shared among riders.
 */
public interface CostSharingStrategy {

    /**
     * Calculates the estimated fare share for a prospective seat request.
     *
     * @param ride target ride
     * @param seatsRequested number of seats requested
     * @param distanceKm passenger travel distance in kilometers
     * @return estimated fare in PKR
     */
    double estimateShare(Ride ride, int seatsRequested, double distanceKm);

    /**
     * Recomputes fare shares for all active bookings on a ride.
     *
     * @param ride ride whose cost is shared
     * @param activeBookings confirmed/active bookings
     * @return map of booking ID to updated fare share in PKR
     */
    Map<Long, Double> allocateShares(Ride ride, List<Booking> activeBookings);
}
