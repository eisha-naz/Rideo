package com.rideo.pattern.strategy;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Flexible cancellation policy: free if cancelled more than 2 hours before departure; 15% otherwise.
 */
public class FlexibleCancellationPolicy implements CancellationPolicyStrategy {

    @Override
    public double calculatePenalty(double fareShare, LocalDateTime departureTime, LocalDateTime cancelledAt) {
        if (fareShare <= 0 || departureTime == null || cancelledAt == null) {
            return 0.0;
        }
        long minutesBefore = Duration.between(cancelledAt, departureTime).toMinutes();
        if (minutesBefore > 120) {
            return 0.0;
        }
        return Math.round(fareShare * 0.15 * 100.0) / 100.0;
    }

    @Override
    public String describeRule() {
        return "Flexible Policy: 0% fee (> 2h notice), 15% fee within 2 hours of departure.";
    }
}
