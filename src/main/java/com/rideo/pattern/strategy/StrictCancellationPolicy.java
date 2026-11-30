package com.rideo.pattern.strategy;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Strict cancellation policy: 25% (>6h), 50% (1h-6h), 100% (<1h before departure).
 */
public class StrictCancellationPolicy implements CancellationPolicyStrategy {

    @Override
    public double calculatePenalty(double fareShare, LocalDateTime departureTime, LocalDateTime cancelledAt) {
        if (fareShare <= 0 || departureTime == null || cancelledAt == null) {
            return 0.0;
        }
        long minutesBefore = Duration.between(cancelledAt, departureTime).toMinutes();
        double rate;
        if (minutesBefore > 360) {
            rate = 0.25;
        } else if (minutesBefore >= 60) {
            rate = 0.50;
        } else {
            rate = 1.00;
        }
        return Math.round(fareShare * rate * 100.0) / 100.0;
    }

    @Override
    public String describeRule() {
        return "Strict Policy: 25% (>6h), 50% (1-6h), 100% (<1h before departure).";
    }
}
