package com.rideo.pattern.strategy;

import java.time.LocalDateTime;

/**
 * Strategy pattern interface defining administrator-selectable cancellation fee policies.
 */
public interface CancellationPolicyStrategy {

    /**
     * Computes the cancellation fee in PKR based on fare amount and notice window.
     *
     * @param fareShare booking's fare share in PKR
     * @param departureTime scheduled departure timestamp
     * @param cancelledAt timestamp when cancellation occurs
     * @return penalty fee in PKR (0.0 if free cancellation)
     */
    double calculatePenalty(double fareShare, LocalDateTime departureTime, LocalDateTime cancelledAt);

    /**
     * Returns a concise human-readable summary of this cancellation rule.
     *
     * @return policy description
     */
    String describeRule();
}
