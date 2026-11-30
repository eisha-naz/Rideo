package com.rideo.model;

import jakarta.persistence.*;
import com.rideo.persistence.file.Identifiable;

/**
 * Global administrator-configured platform settings and policy selections.
 */
@Entity
@Table(name = "platform_settings")
public class PlatformSettings implements Identifiable {

    @Id
    private Long id = 1L;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CancellationPolicyType activeCancellationPolicy = CancellationPolicyType.MODERATE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CostStrategyType defaultCostStrategy = CostStrategyType.EQUAL_SPLIT;

    @Column(nullable = false)
    private int maxSeatsPerBooking = 3;

    @Column(nullable = false)
    private boolean requireNuEmailDomain = true;

    @Column(nullable = false, length = 240)
    private String announcementBanner = "FAST-NUCES Carpool Guidelines: Always verify plate numbers before boarding.";

    /** Default constructor required by JPA/Hibernate. */
    public PlatformSettings() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CancellationPolicyType getActiveCancellationPolicy() { return activeCancellationPolicy; }
    public void setActiveCancellationPolicy(CancellationPolicyType activeCancellationPolicy) {
        this.activeCancellationPolicy = activeCancellationPolicy;
    }

    public CostStrategyType getDefaultCostStrategy() { return defaultCostStrategy; }
    public void setDefaultCostStrategy(CostStrategyType defaultCostStrategy) {
        this.defaultCostStrategy = defaultCostStrategy;
    }

    public int getMaxSeatsPerBooking() { return maxSeatsPerBooking; }
    public void setMaxSeatsPerBooking(int maxSeatsPerBooking) { this.maxSeatsPerBooking = maxSeatsPerBooking; }

    public boolean isRequireNuEmailDomain() { return requireNuEmailDomain; }
    public void setRequireNuEmailDomain(boolean requireNuEmailDomain) {
        this.requireNuEmailDomain = requireNuEmailDomain;
    }

    public String getAnnouncementBanner() { return announcementBanner; }
    public void setAnnouncementBanner(String announcementBanner) {
        this.announcementBanner = announcementBanner;
    }
}
