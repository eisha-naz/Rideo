package com.rideo.state;

import com.rideo.model.*;
import com.rideo.pattern.state.*;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for all {@link BookingState} implementations and transitions.
 * No database interaction — transitions are purely in-memory.
 *
 * @author Rideo Team
 */
class BookingStateTest {

    private static User makeUser(String name, Role role) {
        User u = new User();
        u.setName(name);
        u.setEmail(name.toLowerCase() + "@test.com");
        u.setRole(role);
        return u;
    }

    private static Ride freshRide() {
        Ride r = new Ride();
        r.setStatus(RideStatus.REQUESTED);
        r.setTotalSeats(4);
        r.setAvailableSeats(4);
        r.setTotalCost(800.0);
        r.setRouteDistanceKm(20.0);
        r.setOrigin("A");
        r.setDestination("B");
        r.setDepartureTime(LocalDateTime.now().plusHours(5));
        return r;
    }

    private static Booking freshBooking() {
        User driver = makeUser("Driver", Role.DRIVER);
        User rider  = makeUser("Rider",  Role.RIDER);
        Ride ride   = freshRide();
        ride.setDriver(driver);
        return new Booking(ride, rider, 1, "Gate 1", 10.0, 200.0);
    }

    // ── BookingState.of factory ────────────────────────────────────────

    @Test
    @DisplayName("BookingState.of(REQUESTED) → RequestedBookingState")
    void of_requested() {
        assertInstanceOf(RequestedBookingState.class, BookingState.of(BookingStatus.REQUESTED));
    }

    @Test
    @DisplayName("BookingState.of(ACCEPTED) → AcceptedBookingState")
    void of_accepted() {
        assertInstanceOf(AcceptedBookingState.class, BookingState.of(BookingStatus.ACCEPTED));
    }

    @Test
    @DisplayName("BookingState.of(ONGOING) → OngoingBookingState")
    void of_ongoing() {
        assertInstanceOf(OngoingBookingState.class, BookingState.of(BookingStatus.ONGOING));
    }

    @Test
    @DisplayName("BookingState.of(COMPLETED) → CompletedBookingState")
    void of_completed() {
        assertInstanceOf(CompletedBookingState.class, BookingState.of(BookingStatus.COMPLETED));
    }

    @Test
    @DisplayName("BookingState.of(CANCELLED) → CancelledBookingState")
    void of_cancelled() {
        assertInstanceOf(CancelledBookingState.class, BookingState.of(BookingStatus.CANCELLED));
    }

    @Test
    @DisplayName("BookingState.of(REJECTED) → RejectedBookingState")
    void of_rejected() {
        assertInstanceOf(RejectedBookingState.class, BookingState.of(BookingStatus.REJECTED));
    }

    // ── REQUESTED transitions ──────────────────────────────────────────

    @Test
    @DisplayName("REQUESTED → accept() → status becomes ACCEPTED")
    void requested_accept_setsAccepted() {
        Booking b = freshBooking();
        BookingState.of(BookingStatus.REQUESTED).accept(b);
        assertEquals(BookingStatus.ACCEPTED, b.getStatus());
    }

    @Test
    @DisplayName("REQUESTED → reject() → status becomes REJECTED")
    void requested_reject_setsRejected() {
        Booking b = freshBooking();
        BookingState.of(BookingStatus.REQUESTED).reject(b);
        assertEquals(BookingStatus.REJECTED, b.getStatus());
    }

    @Test
    @DisplayName("REQUESTED → cancel(0.0) → status becomes CANCELLED")
    void requested_cancel_setsCancelled() {
        Booking b = freshBooking();
        BookingState.of(BookingStatus.REQUESTED).cancel(b, 0.0);
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
    }

    // ── ACCEPTED transitions ───────────────────────────────────────────

    @Test
    @DisplayName("ACCEPTED → start() → status becomes ONGOING")
    void accepted_start_setsOngoing() {
        Booking b = freshBooking();
        b.setStatus(BookingStatus.ACCEPTED);
        BookingState.of(BookingStatus.ACCEPTED).start(b);
        assertEquals(BookingStatus.ONGOING, b.getStatus());
    }

    @Test
    @DisplayName("ACCEPTED → cancel(100.0) → status CANCELLED, cancellationFee=100")
    void accepted_cancel_setsFeeThenCancelled() {
        Booking b = freshBooking();
        b.setStatus(BookingStatus.ACCEPTED);
        BookingState.of(BookingStatus.ACCEPTED).cancel(b, 100.0);
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
        assertEquals(100.0, b.getCancellationFee(), 0.001);
    }

    // ── ONGOING transitions ────────────────────────────────────────────

    @Test
    @DisplayName("ONGOING → complete() → status becomes COMPLETED")
    void ongoing_complete_setsCompleted() {
        Booking b = freshBooking();
        b.setStatus(BookingStatus.ONGOING);
        BookingState.of(BookingStatus.ONGOING).complete(b);
        assertEquals(BookingStatus.COMPLETED, b.getStatus());
    }

    // ── Terminal state guards ──────────────────────────────────────────

    @Test
    @DisplayName("COMPLETED → accept() throws IllegalStateException")
    void completed_accept_throws() {
        Booking b = freshBooking();
        b.setStatus(BookingStatus.COMPLETED);
        assertThrows(IllegalStateException.class,
                () -> BookingState.of(BookingStatus.COMPLETED).accept(b));
    }

    @Test
    @DisplayName("COMPLETED → cancel() throws IllegalStateException")
    void completed_cancel_throws() {
        Booking b = freshBooking();
        b.setStatus(BookingStatus.COMPLETED);
        assertThrows(IllegalStateException.class,
                () -> BookingState.of(BookingStatus.COMPLETED).cancel(b, 0.0));
    }

    @Test
    @DisplayName("REJECTED → accept() throws IllegalStateException")
    void rejected_accept_throws() {
        Booking b = freshBooking();
        b.setStatus(BookingStatus.REJECTED);
        assertThrows(IllegalStateException.class,
                () -> BookingState.of(BookingStatus.REJECTED).accept(b));
    }

    @Test
    @DisplayName("CANCELLED → start() throws IllegalStateException")
    void cancelled_start_throws() {
        Booking b = freshBooking();
        b.setStatus(BookingStatus.CANCELLED);
        assertThrows(IllegalStateException.class,
                () -> BookingState.of(BookingStatus.CANCELLED).start(b));
    }

    // ── canCancel ─────────────────────────────────────────────────────

    @Test
    @DisplayName("canCancel() = true for REQUESTED and ACCEPTED")
    void canCancel_requestedAndAccepted_true() {
        assertTrue(BookingState.of(BookingStatus.REQUESTED).canCancel());
        assertTrue(BookingState.of(BookingStatus.ACCEPTED).canCancel());
    }

    @Test
    @DisplayName("canCancel() = false for COMPLETED, CANCELLED, REJECTED")
    void canCancel_terminalStates_false() {
        assertFalse(BookingState.of(BookingStatus.COMPLETED).canCancel());
        assertFalse(BookingState.of(BookingStatus.CANCELLED).canCancel());
        assertFalse(BookingState.of(BookingStatus.REJECTED).canCancel());
    }

    // ── Full lifecycle chain ───────────────────────────────────────────

    @Test
    @DisplayName("Full lifecycle: REQUESTED → ACCEPTED → ONGOING → COMPLETED")
    void fullLifecycle_requestedToCompleted() {
        Booking b = freshBooking();

        // REQUESTED → ACCEPTED
        BookingState.of(b.getStatus()).accept(b);
        assertEquals(BookingStatus.ACCEPTED, b.getStatus());

        // ACCEPTED → ONGOING
        BookingState.of(b.getStatus()).start(b);
        assertEquals(BookingStatus.ONGOING, b.getStatus());

        // ONGOING → COMPLETED
        BookingState.of(b.getStatus()).complete(b);
        assertEquals(BookingStatus.COMPLETED, b.getStatus());
    }
}
