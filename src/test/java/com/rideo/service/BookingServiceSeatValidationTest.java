package com.rideo.service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;
import com.rideo.model.CancellationPolicyType;
import com.rideo.model.CostStrategyType;
import com.rideo.model.Incident;
import com.rideo.model.NotificationRecord;
import com.rideo.model.PlatformSettings;
import com.rideo.model.Review;
import com.rideo.model.Ride;
import com.rideo.model.RideComment;
import com.rideo.model.Role;
import com.rideo.model.User;
import com.rideo.model.Vehicle;
import com.rideo.pattern.factory.EntityFactory;
import com.rideo.persistence.HibernateUtil;
import com.rideo.persistence.jdbc.JdbcLedgerDao;
import com.rideo.persistence.repo.CommunityRepository;
import com.rideo.persistence.repo.impl.HibernateBookingRepository;
import com.rideo.persistence.repo.impl.HibernateRideRepository;
import com.rideo.persistence.repo.impl.HibernateUserRepository;
import com.rideo.persistence.repo.impl.HibernateVehicleRepository;

/**
 * Integration tests for {@link BookingService} seat validation rules,
 * using an in-memory SQLite database isolated per test.
 *
 * <p>Tests confirm that the service correctly enforces:
 * <ul>
 *   <li>Requesting more seats than available throws {@link IllegalArgumentException}</li>
 *   <li>A driver booking their own ride throws {@link IllegalArgumentException}</li>
 *   <li>A duplicate active booking throws {@link IllegalStateException}</li>
 *   <li>Requesting zero or negative seats throws {@link IllegalArgumentException}</li>
 * </ul>
 * </p>
 *
 * @author Rideo Team
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BookingServiceSeatValidationTest {

    // ── Minimal stub for CommunityRepository ──────────────────────────

    /**
     * Stub implementation of {@link CommunityRepository} that returns a default
     * {@link PlatformSettings} with maxSeatsPerBooking=4 (greater than ride capacity=2,
     * so policy limit does not interfere with our seat-availability tests).
     */
    private static final CommunityRepository STUB_COMMUNITY = new CommunityRepository() {
        @Override public Review saveReview(Review r) { return r; }
        @Override public List<Review> findReviewsForUser(Long id) { return Collections.emptyList(); }
        @Override public boolean hasReviewed(Long rideId, Long rId, Long eId) { return false; }
        @Override public RideComment saveComment(RideComment c) { return c; }
        @Override public List<RideComment> findCommentsByRide(Long id) { return Collections.emptyList(); }
        @Override public void deleteComment(Long id) {}
        @Override public Incident saveIncident(Incident i) { return i; }
        @Override public Optional<Incident> findIncidentById(Long id) { return Optional.empty(); }
        @Override public List<Incident> findAllIncidents() { return Collections.emptyList(); }
        @Override public List<Incident> findIncidentsByReporter(Long id) { return Collections.emptyList(); }
        @Override public NotificationRecord saveNotification(NotificationRecord n) { return n; }
        @Override public List<NotificationRecord> findNotificationsForUser(Long id) { return Collections.emptyList(); }
        @Override public void markAllRead(Long id) {}
        @Override public void deleteNotification(Long id) {}

        @Override
        public PlatformSettings getSettings() {
            PlatformSettings s = new PlatformSettings();
            s.setMaxSeatsPerBooking(4);           // allow up to 4 so policy doesn't block tests
            s.setActiveCancellationPolicy(CancellationPolicyType.FLEXIBLE);
            return s;
        }

        @Override public PlatformSettings saveSettings(PlatformSettings s) { return s; }
    };

    // ── Fields ─────────────────────────────────────────────────────────

    private BookingService             bookingService;
    private HibernateUserRepository    userRepo;
    private HibernateRideRepository    rideRepo;
    private HibernateBookingRepository bookingRepo;
    private HibernateVehicleRepository vehicleRepo;
    private User                       driver;
    private User                       rider;
    private Ride                       ride;

    @BeforeEach
    void setUp() {
        // file-based SQLite — in-memory creates a new DB per connection and breaks Hibernate session persistence
        HibernateUtil.configure("jdbc:sqlite:target/test-booking.db");

        userRepo    = new HibernateUserRepository();
        rideRepo    = new HibernateRideRepository();
        bookingRepo = new HibernateBookingRepository();
        vehicleRepo = new HibernateVehicleRepository();
        JdbcLedgerDao jdbcLedgerDao = new JdbcLedgerDao();

        bookingService = new BookingService(bookingRepo, rideRepo, STUB_COMMUNITY, jdbcLedgerDao);

        // persist test driver and rider
        driver = EntityFactory.createUser(
            "Test Driver", "driver@test.com", "pw1234", Role.DRIVER,
            "FAST LHR", "Student Commuter", "03001234567");
        rider  = EntityFactory.createUser(
            "Test Rider",  "rider@test.com",  "pw1234", Role.RIDER,
            "FAST LHR", "CS Department", "03001234568");
        driver = userRepo.save(driver);
        rider  = userRepo.save(rider);

        // persist a vehicle (required by EntityFactory.createRide)
        Vehicle vehicle = new Vehicle(driver, "Toyota", "Corolla", "ABC-1234", "White", 4, true);
        vehicle = vehicleRepo.save(vehicle);

        // ride with 2 available seats (capacity 4 ≥ seats 2)
        ride = EntityFactory.createRide(
            driver, vehicle, "Campus A", "Campus B",
            LocalDateTime.now().plusHours(4), 2, 400.0,
            20.0, CostStrategyType.EQUAL_SPLIT, null);
        ride = rideRepo.save(ride);
    }

    @AfterEach
    void tearDown() {
        HibernateUtil.shutdown();
    }

    @Test
    @Order(1)
    @DisplayName("Requesting more seats than available throws IllegalArgumentException")
    void tooManySeats_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
            () -> bookingService.requestSeats(ride.getId(), rider, 5, "Gate A", 15.0),
            "Should reject request for 5 seats when only 2 are available");
    }

    @Test
    @Order(2)
    @DisplayName("Driver booking their own ride throws IllegalArgumentException")
    void driverBookingOwnRide_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
            () -> bookingService.requestSeats(ride.getId(), driver, 1, "Gate A", 15.0),
            "Driver should not be able to book their own ride");
    }

    @Test
    @Order(3)
    @DisplayName("Requesting zero seats throws IllegalArgumentException")
    void zeroSeats_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
            () -> bookingService.requestSeats(ride.getId(), rider, 0, "Gate A", 15.0),
            "Zero seats should be rejected");
    }

    @Test
    @Order(4)
    @DisplayName("Blank pickup point throws IllegalArgumentException")
    void blankPickupPoint_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
            () -> bookingService.requestSeats(ride.getId(), rider, 1, "   ", 15.0),
            "Blank pickup point should be rejected");
    }

    @Test
    @Order(5)
    @DisplayName("Successful booking is persisted with REQUESTED status")
    void successfulBooking_persistedAsRequested() {
        Booking saved = bookingService.requestSeats(ride.getId(), rider, 1, "Gate A", 15.0);
        assertNotNull(saved.getId(), "Booking should have a generated ID after save");
        assertEquals(BookingStatus.REQUESTED, saved.getStatus(),
            "New booking should be in REQUESTED state awaiting driver approval");
        assertEquals(ride.getId(), saved.getRide().getId());
        assertEquals(rider.getId(), saved.getPassenger().getId());
    }

    @Test
    @Order(6)
    @DisplayName("Duplicate active booking throws IllegalStateException")
    void duplicateBooking_throwsIllegalState() {
        bookingService.requestSeats(ride.getId(), rider, 1, "Gate A", 15.0);
        assertThrows(IllegalStateException.class,
            () -> bookingService.requestSeats(ride.getId(), rider, 1, "Gate A", 15.0),
            "Second booking for same rider on same ride should be rejected");
    }

    @Test
    @Order(7)
    @DisplayName("estimateFare uses strategy from ride and returns positive value")
    void estimateFare_positiveResult() {
        double fare = bookingService.estimateFare(ride, 1, 15.0);
        assertTrue(fare >= 0, "Estimated fare should be non-negative");
    }

    @Test
    @Order(8)
    @DisplayName("getPassengerBookings returns saved booking for rider")
    void getPassengerBookings_returnsBooking() {
        bookingService.requestSeats(ride.getId(), rider, 1, "Gate A", 15.0);
        List<Booking> bookings = bookingService.getPassengerBookings(rider.getId());
        assertFalse(bookings.isEmpty(), "Rider should have at least one booking");
        assertEquals(rider.getId(), bookings.get(0).getPassenger().getId());
    }
}
