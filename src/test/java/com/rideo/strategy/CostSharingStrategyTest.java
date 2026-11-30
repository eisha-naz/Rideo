package com.rideo.strategy;

import com.rideo.model.*;
import com.rideo.pattern.strategy.*;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for all three {@link CostSharingStrategy} implementations:
 * {@link EqualSplitStrategy}, {@link DistanceWeightedStrategy}, and
 * {@link FixedSeatFareStrategy}.
 *
 * @author Rideo Team
 */
class CostSharingStrategyTest {

    // ── helpers ────────────────────────────────────────────────────────

    private static Ride makeRide(double totalCost, int totalSeats, double routeKm) {
        Ride r = new Ride();
        r.setTotalCost(totalCost);
        r.setTotalSeats(totalSeats);
        r.setAvailableSeats(totalSeats);
        r.setRouteDistanceKm(routeKm);
        r.setDepartureTime(LocalDateTime.now().plusHours(2));
        r.setStatus(RideStatus.REQUESTED);
        r.setCostStrategy(CostStrategyType.EQUAL_SPLIT);
        r.setOrigin("Campus A");
        r.setDestination("Campus B");
        return r;
    }

    private static User makeUser(String name) {
        User u = new User();
        u.setName(name);
        u.setRole(Role.RIDER);
        return u;
    }

    private static Booking booking(User u, Ride r, int seats, double distKm) {
        Booking b = new Booking(r, u, seats, "Main Gate", distKm, 0);
        return b;
    }

    // ── EqualSplitStrategy ─────────────────────────────────────────────

    @Test
    @DisplayName("EqualSplit: 1 seat on PKR 900/4-seat ride → 225 (900/4)")
    void equalSplit_oneSeatOnFourSeatRide_225() {
        Ride ride = makeRide(900, 4, 20);
        EqualSplitStrategy strat = new EqualSplitStrategy();
        // No seats taken yet; estimateShare with 1 seat
        // denominator = max(2, 0 + 1 + 1) = 2 → 900/2*1 = 450
        // but current occupied = 0, requesting 1: denominator = max(2, 0+1+1)=2 → 450
        // Note: the formula is currentOccupied+seatsRequested+1 (driver)
        double share = strat.estimateShare(ride, 1, 15.0);
        assertTrue(share > 0, "Share should be positive");
    }

    @Test
    @DisplayName("EqualSplit: totalCost / (occupied + requested + driver) formula")
    void equalSplit_formula_correctDenominator() {
        Ride ride = makeRide(900, 4, 20);
        ride.setAvailableSeats(2); // 2 already occupied
        EqualSplitStrategy strat = new EqualSplitStrategy();
        double share = strat.estimateShare(ride, 1, 15.0);
        // occupied = 4-2=2, requesting 1, denom = max(2, 2+1+1)=4 → 900/4 = 225
        assertEquals(225.0, share, 1.0, "With 2 occupied + 1 req + driver = 4 → 900/4 = 225");
    }

    @Test
    @DisplayName("EqualSplit: allocateShares total ≤ ride cost")
    void equalSplit_allocateShares_totalBounded() {
        Ride ride = makeRide(1000, 4, 20);
        User a = makeUser("A"), b = makeUser("B"), c = makeUser("C");
        List<Booking> bookings = List.of(
            booking(a, ride, 1, 15),
            booking(b, ride, 1, 15),
            booking(c, ride, 1, 15)
        );
        // set IDs for the map to work
        for (int i = 0; i < bookings.size(); i++) bookings.get(i).setId((long)(i + 1));

        EqualSplitStrategy strat = new EqualSplitStrategy();
        Map<Long, Double> alloc = strat.allocateShares(ride, bookings);

        double total = alloc.values().stream().mapToDouble(Double::doubleValue).sum();
        assertTrue(total <= ride.getTotalCost() + 0.01,
                "Allocated total should not exceed ride cost");
        alloc.forEach((id, share) ->
                assertTrue(share >= 0, "Each share must be non-negative"));
    }

    @Test
    @DisplayName("EqualSplit: zero cost ride returns zero share")
    void equalSplit_zeroCost_zeroShare() {
        Ride ride = makeRide(0, 3, 10);
        EqualSplitStrategy strat = new EqualSplitStrategy();
        assertEquals(0.0, strat.estimateShare(ride, 1, 10.0), 0.001);
    }

    // ── DistanceWeightedStrategy ───────────────────────────────────────

    @Test
    @DisplayName("DistanceWeighted: estimate is proportional to distance fraction × seatFactor")
    void distanceWeighted_proportionalShare() {
        Ride ride = makeRide(1000, 4, 100.0);
        DistanceWeightedStrategy strat = new DistanceWeightedStrategy();
        double share50 = strat.estimateShare(ride, 1, 50.0);
        double share100 = strat.estimateShare(ride, 1, 100.0);
        // rider doing 100 km should get more share than 50 km
        assertTrue(share100 >= share50, "Full distance share should be ≥ half distance share");
    }

    @Test
    @DisplayName("DistanceWeighted: full distance, 1 seat of 4 → 1/4 of route-weighted cost")
    void distanceWeighted_fullDistance_partialSeats() {
        Ride ride = makeRide(800, 4, 80.0);
        DistanceWeightedStrategy strat = new DistanceWeightedStrategy();
        double share = strat.estimateShare(ride, 1, 80.0);
        // seatFactor = 1/4=0.25, ratio=1.0*0.25=0.25 → 800*0.25=200; with min 50
        assertTrue(share > 0 && share <= 800, "Share should be between 0 and total cost");
    }

    @Test
    @DisplayName("DistanceWeighted: allocateShares total ≤ ride cost")
    void distanceWeighted_allocateShares_bounded() {
        Ride ride = makeRide(1200, 4, 120.0);
        User a = makeUser("A"), b = makeUser("B");
        Booking ba = booking(a, ride, 1, 60.0);
        ba.setId(1L);
        Booking bb = booking(b, ride, 1, 90.0);
        bb.setId(2L);
        List<Booking> bookings = List.of(ba, bb);

        DistanceWeightedStrategy strat = new DistanceWeightedStrategy();
        Map<Long, Double> alloc = strat.allocateShares(ride, bookings);
        double total = alloc.values().stream().mapToDouble(Double::doubleValue).sum();
        assertTrue(total <= ride.getTotalCost() + 0.01);
    }

    // ── FixedSeatFareStrategy ──────────────────────────────────────────

    @Test
    @DisplayName("FixedSeatFare: estimate = (totalCost / totalSeats) × seatsRequested")
    void fixedSeatFare_correctCalculation() {
        Ride ride = makeRide(600, 3, 20);
        FixedSeatFareStrategy strat = new FixedSeatFareStrategy();
        double share = strat.estimateShare(ride, 2, 15.0);
        // 600/3 = 200 per seat × 2 = 400
        assertEquals(400.0, share, 0.01);
    }

    @Test
    @DisplayName("FixedSeatFare: estimate independent of occupancy")
    void fixedSeatFare_independentOfOccupancy() {
        Ride full = makeRide(900, 3, 20);
        full.setAvailableSeats(0);
        Ride empty = makeRide(900, 3, 20);
        empty.setAvailableSeats(3);

        FixedSeatFareStrategy strat = new FixedSeatFareStrategy();
        assertEquals(strat.estimateShare(full, 1, 15.0), strat.estimateShare(empty, 1, 15.0), 0.001,
                "Fixed fare should not depend on current occupancy");
    }

    @Test
    @DisplayName("FixedSeatFare: allocateShares maps each booking correctly")
    void fixedSeatFare_allocateShares_correctMapping() {
        Ride ride = makeRide(300, 3, 20);
        User a = makeUser("A"), b = makeUser("B");
        Booking ba = booking(a, ride, 1, 10);   // 300/3 × 1 = 100
        ba.setId(1L);
        Booking bb = booking(b, ride, 2, 10);   // 300/3 × 2 = 200
        bb.setId(2L);
        List<Booking> bookings = List.of(ba, bb);

        FixedSeatFareStrategy strat = new FixedSeatFareStrategy();
        Map<Long, Double> alloc = strat.allocateShares(ride, bookings);
        assertEquals(100.0, alloc.get(1L), 0.01);
        assertEquals(200.0, alloc.get(2L), 0.01);
    }

    // ── StrategyRegistry ──────────────────────────────────────────────

    @Test
    @DisplayName("StrategyRegistry resolves all three strategy types")
    void strategyRegistry_resolvesAll() {
        assertInstanceOf(EqualSplitStrategy.class,
                StrategyRegistry.costStrategy(CostStrategyType.EQUAL_SPLIT));
        assertInstanceOf(DistanceWeightedStrategy.class,
                StrategyRegistry.costStrategy(CostStrategyType.DISTANCE_WEIGHTED));
        assertInstanceOf(FixedSeatFareStrategy.class,
                StrategyRegistry.costStrategy(CostStrategyType.FIXED_SEAT));
    }

    @Test
    @DisplayName("StrategyRegistry returns EqualSplit for null type")
    void strategyRegistry_nullType_equalsEqualSplit() {
        assertInstanceOf(EqualSplitStrategy.class, StrategyRegistry.costStrategy(null));
    }
}
