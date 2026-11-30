package com.rideo.pattern.strategy;

import com.rideo.model.Booking;
import com.rideo.model.Ride;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Splits a ride's total cost equally across all confirmed rider seats (plus driver slot).
 */
public class EqualSplitStrategy implements CostSharingStrategy {

    @Override
    public double estimateShare(Ride ride, int seatsRequested, double distanceKm) {
        int currentOccupied = Math.max(0, ride.getTotalSeats() - ride.getAvailableSeats());
        int denominator = Math.max(2, currentOccupied + seatsRequested + 1); // riders + driver
        double perSeat = ride.getTotalCost() / denominator;
        return roundPkr(perSeat * Math.max(1, seatsRequested));
    }

    @Override
    public Map<Long, Double> allocateShares(Ride ride, List<Booking> activeBookings) {
        Map<Long, Double> shares = new LinkedHashMap<>();
        if (activeBookings == null || activeBookings.isEmpty()) {
            return shares;
        }
        int totalBookedSeats = activeBookings.stream().mapToInt(Booking::getSeatsRequested).sum();
        int participants = Math.max(1, totalBookedSeats + 1); // +1 for driver sharing fuel
        double perSeat = ride.getTotalCost() / participants;
        for (Booking b : activeBookings) {
            if (b.getId() != null) {
                shares.put(b.getId(), roundPkr(perSeat * b.getSeatsRequested()));
            }
        }
        return shares;
    }

    private double roundPkr(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
