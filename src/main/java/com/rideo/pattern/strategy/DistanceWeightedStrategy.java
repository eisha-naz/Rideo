package com.rideo.pattern.strategy;

import com.rideo.model.Booking;
import com.rideo.model.Ride;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Allocates travel costs proportionally to each passenger's traveled distance and seat count.
 */
public class DistanceWeightedStrategy implements CostSharingStrategy {

    @Override
    public double estimateShare(Ride ride, int seatsRequested, double distanceKm) {
        double routeDist = Math.max(1.0, ride.getRouteDistanceKm());
        double clampedDist = Math.max(1.0, Math.min(routeDist, distanceKm));
        double seatFactor = (double) Math.max(1, seatsRequested) / Math.max(1, ride.getTotalSeats());
        double ratio = (clampedDist / routeDist) * seatFactor;
        return roundPkr(Math.max(50.0, ride.getTotalCost() * ratio));
    }

    @Override
    public Map<Long, Double> allocateShares(Ride ride, List<Booking> activeBookings) {
        Map<Long, Double> shares = new LinkedHashMap<>();
        if (activeBookings == null || activeBookings.isEmpty()) {
            return shares;
        }
        double totalWeight = activeBookings.stream()
            .mapToDouble(b -> Math.max(1.0, b.getDistanceKm()) * Math.max(1, b.getSeatsRequested()))
            .sum();
        // Driver contributes a baseline weight of 1 * routeDistanceKm * 0.4
        double driverWeight = Math.max(1.0, ride.getRouteDistanceKm()) * 0.4;
        double denom = totalWeight + driverWeight;

        for (Booking b : activeBookings) {
            if (b.getId() != null) {
                double w = Math.max(1.0, b.getDistanceKm()) * Math.max(1, b.getSeatsRequested());
                shares.put(b.getId(), roundPkr(ride.getTotalCost() * (w / denom)));
            }
        }
        return shares;
    }

    private double roundPkr(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
