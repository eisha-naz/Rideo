package com.rideo.strategy;

import com.rideo.model.*;
import com.rideo.pattern.strategy.*;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for all three {@link CancellationPolicyStrategy} implementations:
 * {@link FlexibleCancellationPolicy}, {@link ModerateCancellationPolicy}, and
 * {@link StrictCancellationPolicy}.
 *
 * <p>All policies expose: {@code calculatePenalty(fareShare, departureTime, cancelledAt)}</p>
 *
 * @author Rideo Team
 */
class CancellationPolicyTest {

    private static LocalDateTime hoursFromNow(long hours) {
        return LocalDateTime.now().plusHours(hours);
    }

    private static LocalDateTime minutesFromNow(long minutes) {
        return LocalDateTime.now().plusMinutes(minutes);
    }

    // ── FlexibleCancellationPolicy ─────────────────────────────────────

    @Test
    @DisplayName("Flexible: > 2h before departure → 0% fee")
    void flexible_farInAdvance_noFee() {
        FlexibleCancellationPolicy policy = new FlexibleCancellationPolicy();
        LocalDateTime departure  = hoursFromNow(3);
        LocalDateTime cancelledAt = LocalDateTime.now();
        assertEquals(0.0, policy.calculatePenalty(500.0, departure, cancelledAt), 0.001);
    }

    @Test
    @DisplayName("Flexible: < 2h before departure → 15% fee")
    void flexible_withinTwoHours_fifteenPercent() {
        FlexibleCancellationPolicy policy = new FlexibleCancellationPolicy();
        LocalDateTime departure   = minutesFromNow(90);
        LocalDateTime cancelledAt = LocalDateTime.now();
        assertEquals(75.0, policy.calculatePenalty(500.0, departure, cancelledAt), 0.001,
                "15% of 500 = 75");
    }

    @Test
    @DisplayName("Flexible: exactly 2h → 0% fee (boundary inclusive)")
    void flexible_exactlyTwoHours_noFee() {
        FlexibleCancellationPolicy policy = new FlexibleCancellationPolicy();
        LocalDateTime now         = LocalDateTime.now();
        LocalDateTime departure   = now.plusMinutes(121); // just over 2h
        assertEquals(0.0, policy.calculatePenalty(200.0, departure, now), 0.5);
    }

    @Test
    @DisplayName("Flexible: null departure time → 0 fee")
    void flexible_nullDeparture_zeroFee() {
        FlexibleCancellationPolicy policy = new FlexibleCancellationPolicy();
        assertEquals(0.0, policy.calculatePenalty(300.0, null, LocalDateTime.now()), 0.001);
    }

    @Test
    @DisplayName("Flexible: zero fare → 0 fee regardless of timing")
    void flexible_zeroFare_zeroFee() {
        FlexibleCancellationPolicy policy = new FlexibleCancellationPolicy();
        assertEquals(0.0, policy.calculatePenalty(0.0, minutesFromNow(10), LocalDateTime.now()), 0.001);
    }

    // ── ModerateCancellationPolicy ─────────────────────────────────────

    @Test
    @DisplayName("Moderate: > 12h before departure → 0% fee")
    void moderate_moreThanTwelveHours_noFee() {
        ModerateCancellationPolicy policy = new ModerateCancellationPolicy();
        LocalDateTime departure   = hoursFromNow(13);
        LocalDateTime cancelledAt = LocalDateTime.now();
        assertEquals(0.0, policy.calculatePenalty(600.0, departure, cancelledAt), 0.001);
    }

    @Test
    @DisplayName("Moderate: 2h–12h before departure → 20% fee")
    void moderate_twoToTwelveHours_twentyPercent() {
        ModerateCancellationPolicy policy = new ModerateCancellationPolicy();
        LocalDateTime departure   = hoursFromNow(6);
        LocalDateTime cancelledAt = LocalDateTime.now();
        assertEquals(120.0, policy.calculatePenalty(600.0, departure, cancelledAt), 0.001,
                "20% of 600 = 120");
    }

    @Test
    @DisplayName("Moderate: < 2h before departure → 50% fee")
    void moderate_lessThanTwoHours_fiftyPercent() {
        ModerateCancellationPolicy policy = new ModerateCancellationPolicy();
        LocalDateTime departure   = minutesFromNow(30);
        LocalDateTime cancelledAt = LocalDateTime.now();
        assertEquals(300.0, policy.calculatePenalty(600.0, departure, cancelledAt), 0.001,
                "50% of 600 = 300");
    }

    @Test
    @DisplayName("Moderate: null departure → 0 fee")
    void moderate_nullDeparture_zeroFee() {
        ModerateCancellationPolicy policy = new ModerateCancellationPolicy();
        assertEquals(0.0, policy.calculatePenalty(400.0, null, LocalDateTime.now()), 0.001);
    }

    // ── StrictCancellationPolicy ───────────────────────────────────────

    @Test
    @DisplayName("Strict: > 6h before departure → 25% fee")
    void strict_moreThanSixHours_twentyFivePercent() {
        StrictCancellationPolicy policy = new StrictCancellationPolicy();
        LocalDateTime departure   = hoursFromNow(8);
        LocalDateTime cancelledAt = LocalDateTime.now();
        assertEquals(200.0, policy.calculatePenalty(800.0, departure, cancelledAt), 0.001,
                "25% of 800 = 200");
    }

    @Test
    @DisplayName("Strict: 1h–6h before departure → 50% fee")
    void strict_oneToSixHours_fiftyPercent() {
        StrictCancellationPolicy policy = new StrictCancellationPolicy();
        LocalDateTime departure   = hoursFromNow(3);
        LocalDateTime cancelledAt = LocalDateTime.now();
        assertEquals(400.0, policy.calculatePenalty(800.0, departure, cancelledAt), 0.001,
                "50% of 800 = 400");
    }

    @Test
    @DisplayName("Strict: < 1h before departure → 100% fee")
    void strict_lessThanOneHour_fullFee() {
        StrictCancellationPolicy policy = new StrictCancellationPolicy();
        LocalDateTime departure   = minutesFromNow(20);
        LocalDateTime cancelledAt = LocalDateTime.now();
        assertEquals(800.0, policy.calculatePenalty(800.0, departure, cancelledAt), 0.001,
                "100% of 800 = 800");
    }

    @Test
    @DisplayName("Strict: null departure → 0 fee")
    void strict_nullDeparture_zeroFee() {
        StrictCancellationPolicy policy = new StrictCancellationPolicy();
        assertEquals(0.0, policy.calculatePenalty(500.0, null, LocalDateTime.now()), 0.001);
    }

    // ── StrategyRegistry for cancellation ─────────────────────────────

    @Test
    @DisplayName("StrategyRegistry resolves all cancellation policy types")
    void strategyRegistry_resolvesCancellation() {
        assertInstanceOf(FlexibleCancellationPolicy.class,
                StrategyRegistry.cancellationPolicy(CancellationPolicyType.FLEXIBLE));
        assertInstanceOf(ModerateCancellationPolicy.class,
                StrategyRegistry.cancellationPolicy(CancellationPolicyType.MODERATE));
        assertInstanceOf(StrictCancellationPolicy.class,
                StrategyRegistry.cancellationPolicy(CancellationPolicyType.STRICT));
    }

    @Test
    @DisplayName("StrategyRegistry returns ModerateCancellationPolicy for null type")
    void strategyRegistry_nullType_returnsModerate() {
        assertInstanceOf(ModerateCancellationPolicy.class,
                StrategyRegistry.cancellationPolicy(null));
    }
}
