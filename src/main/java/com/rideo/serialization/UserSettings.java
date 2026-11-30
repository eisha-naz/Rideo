package com.rideo.serialization;

import java.io.Serial;
import java.io.Serializable;

/**
 * Serializable per-user UI and travel preferences persisted via Java Object Serialization.
 */
public class UserSettings implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private long userId;
    private String preferredCampus = "FAST Lahore (Faisal Town)";
    private String preferredPickupHub = "Johar Town";
    private boolean animationsEnabled = true;
    private boolean autoSaveReceipts = true;
    private int defaultMinSeats = 1;
    private String accentMood = "Velvet & Burnished Gold";

    /** Default constructor with sensible defaults. */
    public UserSettings() {
    }

    /**
     * Constructs settings bound to a specific user ID.
     *
     * @param userId user identifier
     */
    public UserSettings(long userId) {
        this.userId = userId;
    }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getPreferredCampus() { return preferredCampus; }
    public void setPreferredCampus(String preferredCampus) { this.preferredCampus = preferredCampus; }

    public String getPreferredPickupHub() { return preferredPickupHub; }
    public void setPreferredPickupHub(String preferredPickupHub) { this.preferredPickupHub = preferredPickupHub; }

    public boolean isAnimationsEnabled() { return animationsEnabled; }
    public void setAnimationsEnabled(boolean animationsEnabled) { this.animationsEnabled = animationsEnabled; }

    public boolean isAutoSaveReceipts() { return autoSaveReceipts; }
    public void setAutoSaveReceipts(boolean autoSaveReceipts) { this.autoSaveReceipts = autoSaveReceipts; }

    public int getDefaultMinSeats() { return defaultMinSeats; }
    public void setDefaultMinSeats(int defaultMinSeats) { this.defaultMinSeats = defaultMinSeats; }

    public String getAccentMood() { return accentMood; }
    public void setAccentMood(String accentMood) { this.accentMood = accentMood; }
}
