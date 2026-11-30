package com.rideo.model;

/**
 * Enumerates administrator-configurable cancellation penalty policies.
 */
public enum CancellationPolicyType {
    /** Free cancellation up to 2 hours prior; 15% fee inside 2 hours. */
    FLEXIBLE("Flexible (Free >2h, 15% late)"),
    /** Free cancellation up to 12 hours prior; 20% between 2-12h; 50% inside 2h. */
    MODERATE("Moderate (20% 2-12h, 50% <2h)"),
    /** 25% fee >6h prior; 50% 1-6h prior; 100% under 1h. */
    STRICT("Strict (25% / 50% / 100%)");

    private final String label;

    CancellationPolicyType(String label) {
        this.label = label;
    }

    /**
     * Returns the display label for this policy.
     *
     * @return policy label
     */
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
