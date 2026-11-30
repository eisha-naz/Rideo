package com.rideo.pattern.strategy;

import com.rideo.model.Booking;
import com.rideo.model.Ride;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Charges each booking a fixed per-seat fare computed as total ride cost divided by seat capacity.
 */
public class FixedSeatFareStrategy implements CostSharingStrategy {

    @Override
    public double estimateShare(Ride ride, int seatsRequested, double distanceKm) {
        double perSeat = ride.getTotalCost() / Math.max(1, ride.getTotalSeats());
        return roundPkr(perSeat * Math.max(1, seatsRequested));
    }

    @Override
    public Map<Long, Double> allocateShares(Ride ride, List<Booking> activeBookings) {
        Map<Long, Double> shares = new LinkedHashMap<>();
        if (activeBookings == null || activeBookings.isEmpty()) {
            return shares;
        }
        double perSeat = ride.getTotalCost() / Math.max(1, ride.getTotalSeats());
        for (Booking b : activeBookings) {
            if (b.getId() != null) {
                shares.put(b.getId(), roundPkr(perSeat * Math.max(1, b.getSeatsRequested())));
            }
        }
        return shares;
    }

    private double roundPkr(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
