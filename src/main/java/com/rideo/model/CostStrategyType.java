package com.rideo.model;

/**
 * Enumerates the supported travel cost-sharing strategies.
 */
public enum CostStrategyType {
    /** Splits total ride cost equally across all reserved seats. */
    EQUAL_SPLIT("Equal Split"),
    /** Weights each rider's share by their pickup distance relative to total route distance. */
    DISTANCE_WEIGHTED("Distance Weighted"),
    /** Charges a fixed per-seat fare derived from ride cost divided by capacity. */
    FIXED_SEAT("Fixed Per-Seat");

    private final String label;

    CostStrategyType(String label) {
        this.label = label;
    }

    /**
     * Returns the display label for this strategy.
     *
     * @return strategy label
     */
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
