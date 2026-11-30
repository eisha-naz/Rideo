package com.rideo.pattern.strategy;

import com.rideo.model.CancellationPolicyType;
import com.rideo.model.CostStrategyType;

/**
 * Central resolver mapping enum policy identifiers to Strategy implementations.
 */
public final class StrategyRegistry {

    private StrategyRegistry() {
    }

    /**
     * Resolves a {@link CostSharingStrategy} for the specified strategy type.
     *
     * @param type strategy type enum
     * @return concrete cost sharing strategy
     */
    public static CostSharingStrategy costStrategy(CostStrategyType type) {
        if (type == null) {
            return new EqualSplitStrategy();
        }
        return switch (type) {
            case EQUAL_SPLIT -> new EqualSplitStrategy();
            case DISTANCE_WEIGHTED -> new DistanceWeightedStrategy();
            case FIXED_SEAT -> new FixedSeatFareStrategy();
        };
    }

    /**
     * Resolves a {@link CancellationPolicyStrategy} for the specified policy type.
     *
     * @param type cancellation policy enum
     * @return concrete cancellation policy strategy
     */
    public static CancellationPolicyStrategy cancellationPolicy(CancellationPolicyType type) {
        if (type == null) {
            return new ModerateCancellationPolicy();
        }
        return switch (type) {
            case FLEXIBLE -> new FlexibleCancellationPolicy();
            case MODERATE -> new ModerateCancellationPolicy();
            case STRICT -> new StrictCancellationPolicy();
        };
    }
}
