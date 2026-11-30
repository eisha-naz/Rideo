package com.rideo.serialization;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Serializable snapshot of a trip receipt saved to disk via Java Object Serialization.
 */
public class TripReceipt implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String receiptCode;
    private final long bookingId;
    private final long rideId;
    private final String passengerName;
    private final String driverName;
    private final String route;
    private final String pickupPoint;
    private final int seats;
    private final double farePaidPkr;
    private final double cancellationFeePkr;
    private final String status;
    private final String strategyUsed;
    private final LocalDateTime departureTime;
    private final LocalDateTime issuedAt;

    /**
     * Constructs a serializable trip receipt.
     *
     * @param receiptCode unique receipt identifier
     * @param bookingId booking ID
     * @param rideId ride ID
     * @param passengerName rider name
     * @param driverName driver name
     * @param route origin -> destination
     * @param pickupPoint pickup spot
     * @param seats seats booked
     * @param farePaidPkr fare share in PKR
     * @param cancellationFeePkr cancellation fee if any
     * @param status final booking status
     * @param strategyUsed cost-sharing strategy label
     * @param departureTime ride departure time
     */
    public TripReceipt(String receiptCode, long bookingId, long rideId, String passengerName,
                       String driverName, String route, String pickupPoint, int seats,
                       double farePaidPkr, double cancellationFeePkr, String status,
                       String strategyUsed, LocalDateTime departureTime) {
        this.receiptCode = receiptCode;
        this.bookingId = bookingId;
        this.rideId = rideId;
        this.passengerName = passengerName;
        this.driverName = driverName;
        this.route = route;
        this.pickupPoint = pickupPoint;
        this.seats = seats;
        this.farePaidPkr = farePaidPkr;
        this.cancellationFeePkr = cancellationFeePkr;
        this.status = status;
        this.strategyUsed = strategyUsed;
        this.departureTime = departureTime;
        this.issuedAt = LocalDateTime.now();
    }

    public String getReceiptCode() { return receiptCode; }
    public long getBookingId() { return bookingId; }
    public long getRideId() { return rideId; }
    public String getPassengerName() { return passengerName; }
    public String getDriverName() { return driverName; }
    public String getRoute() { return route; }
    public String getPickupPoint() { return pickupPoint; }
    public int getSeats() { return seats; }
    public double getFarePaidPkr() { return farePaidPkr; }
    public double getCancellationFeePkr() { return cancellationFeePkr; }
    public String getStatus() { return status; }
    public String getStrategyUsed() { return strategyUsed; }
    public LocalDateTime getDepartureTime() { return departureTime; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
}
