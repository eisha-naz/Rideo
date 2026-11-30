package com.rideo.model;

/**
 * Lifecycle status of a reported safety or dispute incident.
 */
public enum IncidentStatus {
    /** Newly submitted report awaiting administrator triage. */
    OPEN("Open"),
    /** Under active investigation by an administrator. */
    UNDER_REVIEW("Under Review"),
    /** Resolved with an administrative decision. */
    RESOLVED("Resolved"),
    /** Dismissed as invalid or duplicate. */
    DISMISSED("Dismissed");

    private final String label;

    IncidentStatus(String label) {
        this.label = label;
    }

    /**
     * Returns the display label for this incident status.
     *
     * @return status label
     */
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
