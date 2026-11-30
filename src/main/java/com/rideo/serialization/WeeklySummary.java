package com.rideo.serialization;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Serializable weekly travel and cost-sharing summary for a FAST-NUCES user.
 */
public class WeeklySummary implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final long userId;
    private final String userName;
    private final LocalDate weekStart;
    private final LocalDate weekEnd;
    private final int ridesTaken;
    private final int ridesOffered;
    private final double totalSpentPkr;
    private final double totalCollectedPkr;
    private final double estimatedSavingsPkr;
    private final double cancellationPenaltiesPkr;
    private final LocalDateTime generatedAt;

    /**
     * Constructs a serializable weekly summary snapshot.
     *
     * @param userId user identifier
     * @param userName user display name
     * @param weekStart start date of summary window
     * @param weekEnd end date of summary window
     * @param ridesTaken total rides booked as passenger
     * @param ridesOffered total rides offered as driver
     * @param totalSpentPkr total fare contributed as passenger
     * @param totalCollectedPkr total fare collected as driver
     * @param estimatedSavingsPkr estimated savings over solo travel
     * @param cancellationPenaltiesPkr penalties incurred
     */
    public WeeklySummary(long userId, String userName, LocalDate weekStart, LocalDate weekEnd,
                         int ridesTaken, int ridesOffered, double totalSpentPkr,
                         double totalCollectedPkr, double estimatedSavingsPkr,
                         double cancellationPenaltiesPkr) {
        this.userId = userId;
        this.userName = userName;
        this.weekStart = weekStart;
        this.weekEnd = weekEnd;
        this.ridesTaken = ridesTaken;
        this.ridesOffered = ridesOffered;
        this.totalSpentPkr = totalSpentPkr;
        this.totalCollectedPkr = totalCollectedPkr;
        this.estimatedSavingsPkr = estimatedSavingsPkr;
        this.cancellationPenaltiesPkr = cancellationPenaltiesPkr;
        this.generatedAt = LocalDateTime.now();
    }

    public long getUserId() { return userId; }
    public String getUserName() { return userName; }
    public LocalDate getWeekStart() { return weekStart; }
    public LocalDate getWeekEnd() { return weekEnd; }
    public int getRidesTaken() { return ridesTaken; }
    public int getRidesOffered() { return ridesOffered; }
    public double getTotalSpentPkr() { return totalSpentPkr; }
    public double getTotalCollectedPkr() { return totalCollectedPkr; }
    /** Alias for {@link #getTotalCollectedPkr()} used by WalletView. */
    public double getTotalEarnedPkr() { return totalCollectedPkr; }
    public double getEstimatedSavingsPkr() { return estimatedSavingsPkr; }
    public double getCancellationPenaltiesPkr() { return cancellationPenaltiesPkr; }
    /** Alias for {@link #getCancellationPenaltiesPkr()} used by WalletView. */
    public double getCancellationFeesPkr() { return cancellationPenaltiesPkr; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
}
