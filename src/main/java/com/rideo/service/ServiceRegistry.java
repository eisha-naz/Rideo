package com.rideo.service;

import com.rideo.model.NotificationRecord;
import com.rideo.pattern.observer.RideEvent;
import com.rideo.pattern.observer.RideEventBus;
import com.rideo.persistence.jdbc.JdbcLedgerDao;
import com.rideo.persistence.repo.BookingRepository;
import com.rideo.persistence.repo.CampusLocationRepository;
import com.rideo.persistence.repo.CommunityRepository;
import com.rideo.persistence.repo.RideRepository;
import com.rideo.persistence.repo.UserRepository;
import com.rideo.persistence.repo.VehicleRepository;
import com.rideo.persistence.repo.impl.file.FileBookingRepository;
import com.rideo.persistence.repo.impl.file.FileCampusLocationRepository;
import com.rideo.persistence.repo.impl.file.FileCommunityRepository;
import com.rideo.persistence.repo.impl.file.FileRideRepository;
import com.rideo.persistence.repo.impl.file.FileUserRepository;
import com.rideo.persistence.repo.impl.file.FileVehicleRepository;
import com.rideo.serialization.SerializationStore;

/**
 * Central application dependency wiring for repositories, business services,
 * and the persistent Observer notification bridge.
 */
public final class ServiceRegistry {

    private static volatile ServiceRegistry instance;

    private final UserRepository userRepo;
    private final VehicleRepository vehicleRepo;
    private final CampusLocationRepository locationRepo;
    private final RideRepository rideRepo;
    private final BookingRepository bookingRepo;
    private final CommunityRepository communityRepo;
    private final JdbcLedgerDao jdbcLedgerDao;
    private final SerializationStore serializationStore;

    private final AuthService authService;
    private final VehicleService vehicleService;
    private final RideService rideService;
    private final BookingService bookingService;
    private final CommunityService communityService;
    private final GovernanceAndAnalyticsService governanceService;

    private ServiceRegistry() {
        // Use file-based repositories (no SQL/Hibernate — works without a database).
        // Hibernate implementations are preserved in src/main/java/com/rideo/persistence/repo/impl/
        // for submission/academic purposes but are not instantiated at runtime.
        this.userRepo = new FileUserRepository();
        this.vehicleRepo = new FileVehicleRepository();
        this.locationRepo = new FileCampusLocationRepository();
        this.rideRepo = new FileRideRepository();
        this.bookingRepo = new FileBookingRepository();
        this.communityRepo = new FileCommunityRepository();
        this.jdbcLedgerDao = new JdbcLedgerDao();
        this.serializationStore = new SerializationStore();

        this.authService = new AuthService(userRepo, communityRepo);
        this.vehicleService = new VehicleService(vehicleRepo);
        this.rideService = new RideService(rideRepo, vehicleRepo, bookingRepo, serializationStore);
        this.bookingService = new BookingService(bookingRepo, rideRepo, communityRepo, jdbcLedgerDao);
        this.communityService = new CommunityService(communityRepo, userRepo, rideRepo, bookingRepo);
        this.governanceService = new GovernanceAndAnalyticsService(
            locationRepo, communityRepo, jdbcLedgerDao, serializationStore);

        registerPersistentNotificationObserver();
    }

    /**
     * Returns the shared {@link ServiceRegistry} singleton.
     *
     * @return initialized registry
     */
    public static ServiceRegistry get() {
        if (instance == null) {
            synchronized (ServiceRegistry.class) {
                if (instance == null) {
                    instance = new ServiceRegistry();
                }
            }
        }
        return instance;
    }

    /**
     * Resets the singleton instance (primarily for test isolation).
     */
    public static synchronized void reset() {
        instance = null;
    }

    private void registerPersistentNotificationObserver() {
        RideEventBus.getInstance().subscribe(this::persistEventNotification);
    }

    private void persistEventNotification(RideEvent event) {
        if (event.targetUserId() == null) {
            return;
        }
        userRepo.findById(event.targetUserId()).ifPresent(recipient ->
            communityRepo.saveNotification(new NotificationRecord(
                recipient, event.title(), event.message(), event.category()))
        );
    }

    public AuthService auth() { return authService; }
    public VehicleService vehicles() { return vehicleService; }
    public RideService rides() { return rideService; }
    public BookingService bookings() { return bookingService; }
    public CommunityService community() { return communityService; }
    public GovernanceAndAnalyticsService governance() { return governanceService; }

    public UserRepository userRepo() { return userRepo; }
    public CampusLocationRepository locationRepo() { return locationRepo; }
    public CommunityRepository communityRepo() { return communityRepo; }
}
