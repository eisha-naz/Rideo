package com.rideo.pattern.strategy;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Moderate cancellation policy: 0% (>12h), 20% (2h-12h), 50% (<2h before departure).
 */
public class ModerateCancellationPolicy implements CancellationPolicyStrategy {

    @Override
    public double calculatePenalty(double fareShare, LocalDateTime departureTime, LocalDateTime cancelledAt) {
        if (fareShare <= 0 || departureTime == null || cancelledAt == null) {
            return 0.0;
        }
        long minutesBefore = Duration.between(cancelledAt, departureTime).toMinutes();
        double rate;
        if (minutesBefore > 720) {
            rate = 0.0;
        } else if (minutesBefore >= 120) {
            rate = 0.20;
        } else {
            rate = 0.50;
        }
        return Math.round(fareShare * rate * 100.0) / 100.0;
    }

    @Override
    public String describeRule() {
        return "Moderate Policy: 0% (>12h), 20% (2-12h), 50% (<2h before departure).";
    }
}
