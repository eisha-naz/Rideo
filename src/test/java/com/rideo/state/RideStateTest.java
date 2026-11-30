package com.rideo.state;

import com.rideo.model.*;
import com.rideo.pattern.state.*;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for all {@link RideState} implementations and ride lifecycle transitions.
 *
 * @author Rideo Team
 */
class RideStateTest {

    private static Ride freshRide() {
        Ride r = new Ride();
        r.setStatus(RideStatus.REQUESTED);
        r.setTotalSeats(4);
        r.setAvailableSeats(4);
        r.setTotalCost(800.0);
        r.setDepartureTime(LocalDateTime.now().plusHours(3));
        return r;
    }

    // ── RideState.of factory ───────────────────────────────────────────

    @Test
    @DisplayName("RideState.of(REQUESTED) → RequestedRideState")
    void of_requested() {
        assertInstanceOf(RequestedRideState.class, RideState.of(RideStatus.REQUESTED));
    }

    @Test
    @DisplayName("RideState.of(ACCEPTED) → AcceptedRideState")
    void of_accepted() {
        assertInstanceOf(AcceptedRideState.class, RideState.of(RideStatus.ACCEPTED));
    }

    @Test
    @DisplayName("RideState.of(ONGOING) → OngoingRideState")
    void of_ongoing() {
        assertInstanceOf(OngoingRideState.class, RideState.of(RideStatus.ONGOING));
    }

    @Test
    @DisplayName("RideState.of(COMPLETED) → CompletedRideState")
    void of_completed() {
        assertInstanceOf(CompletedRideState.class, RideState.of(RideStatus.COMPLETED));
    }

    @Test
    @DisplayName("RideState.of(CANCELLED) → CancelledRideState")
    void of_cancelled() {
        assertInstanceOf(CancelledRideState.class, RideState.of(RideStatus.CANCELLED));
    }

    // ── REQUESTED transitions ──────────────────────────────────────────

    @Test
    @DisplayName("REQUESTED → confirm() → status becomes ACCEPTED")
    void requested_confirm_setsAccepted() {
        Ride r = freshRide();
        RideState.of(r.getStatus()).confirm(r);
        assertEquals(RideStatus.ACCEPTED, r.getStatus());
    }

    @Test
    @DisplayName("REQUESTED → start() → status becomes ONGOING")
    void requested_start_setsOngoing() {
        Ride r = freshRide();
        RideState.of(r.getStatus()).start(r);
        assertEquals(RideStatus.ONGOING, r.getStatus());
    }

    @Test
    @DisplayName("REQUESTED → cancel() → status becomes CANCELLED")
    void requested_cancel_setsCancelled() {
        Ride r = freshRide();
        RideState.of(r.getStatus()).cancel(r);
        assertEquals(RideStatus.CANCELLED, r.getStatus());
    }

    // ── ACCEPTED transitions ───────────────────────────────────────────

    @Test
    @DisplayName("ACCEPTED → start() → status becomes ONGOING")
    void accepted_start_setsOngoing() {
        Ride r = freshRide();
        r.setStatus(RideStatus.ACCEPTED);
        RideState.of(r.getStatus()).start(r);
        assertEquals(RideStatus.ONGOING, r.getStatus());
    }

    // ── ONGOING transitions ────────────────────────────────────────────

    @Test
    @DisplayName("ONGOING → complete() → status becomes COMPLETED")
    void ongoing_complete_setsCompleted() {
        Ride r = freshRide();
        r.setStatus(RideStatus.ONGOING);
        RideState.of(r.getStatus()).complete(r);
        assertEquals(RideStatus.COMPLETED, r.getStatus());
    }

    // ── Terminal state guards ──────────────────────────────────────────

    @Test
    @DisplayName("COMPLETED → cancel() throws IllegalStateException")
    void completed_cancel_throws() {
        Ride r = freshRide();
        r.setStatus(RideStatus.COMPLETED);
        assertThrows(IllegalStateException.class,
                () -> RideState.of(r.getStatus()).cancel(r));
    }

    @Test
    @DisplayName("CANCELLED → confirm() throws IllegalStateException")
    void cancelled_confirm_throws() {
        Ride r = freshRide();
        r.setStatus(RideStatus.CANCELLED);
        assertThrows(IllegalStateException.class,
                () -> RideState.of(r.getStatus()).confirm(r));
    }

    @Test
    @DisplayName("COMPLETED → start() throws IllegalStateException")
    void completed_start_throws() {
        Ride r = freshRide();
        r.setStatus(RideStatus.COMPLETED);
        assertThrows(IllegalStateException.class,
                () -> RideState.of(r.getStatus()).start(r));
    }

    // ── canAcceptBookings ──────────────────────────────────────────────

    @Test
    @DisplayName("canAcceptBookings() = true for REQUESTED and ACCEPTED")
    void canAcceptBookings_requestedAndAccepted_true() {
        assertTrue(RideState.of(RideStatus.REQUESTED).canAcceptBookings());
        assertTrue(RideState.of(RideStatus.ACCEPTED).canAcceptBookings());
    }

    @Test
    @DisplayName("canAcceptBookings() = false for ONGOING, COMPLETED, CANCELLED")
    void canAcceptBookings_otherStates_false() {
        assertFalse(RideState.of(RideStatus.ONGOING).canAcceptBookings());
        assertFalse(RideState.of(RideStatus.COMPLETED).canAcceptBookings());
        assertFalse(RideState.of(RideStatus.CANCELLED).canAcceptBookings());
    }

    // ── canEdit ───────────────────────────────────────────────────────

    @Test
    @DisplayName("canEdit() = true for REQUESTED and ACCEPTED")
    void canEdit_requestedAndAccepted_true() {
        assertTrue(RideState.of(RideStatus.REQUESTED).canEdit());
        assertTrue(RideState.of(RideStatus.ACCEPTED).canEdit());
    }

    @Test
    @DisplayName("canEdit() = false for ONGOING, COMPLETED, CANCELLED")
    void canEdit_otherStates_false() {
        assertFalse(RideState.of(RideStatus.ONGOING).canEdit());
        assertFalse(RideState.of(RideStatus.COMPLETED).canEdit());
        assertFalse(RideState.of(RideStatus.CANCELLED).canEdit());
    }

    // ── Full ride lifecycle ────────────────────────────────────────────

    @Test
    @DisplayName("Full lifecycle: REQUESTED → ACCEPTED → ONGOING → COMPLETED")
    void fullLifecycle_requestedToCompleted() {
        Ride r = freshRide();

        RideState.of(r.getStatus()).confirm(r);
        assertEquals(RideStatus.ACCEPTED, r.getStatus());

        RideState.of(r.getStatus()).start(r);
        assertEquals(RideStatus.ONGOING, r.getStatus());

        RideState.of(r.getStatus()).complete(r);
        assertEquals(RideStatus.COMPLETED, r.getStatus());
    }
}
