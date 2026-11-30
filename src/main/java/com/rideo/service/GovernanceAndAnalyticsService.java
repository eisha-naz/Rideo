package com.rideo.service;

import com.rideo.model.Booking;
import com.rideo.model.CampusLocation;
import com.rideo.model.CancellationPolicyType;
import com.rideo.model.CostStrategyType;
import com.rideo.model.PlatformSettings;
import com.rideo.model.Role;
import com.rideo.model.User;
import com.rideo.persistence.jdbc.JdbcLedgerDao;
import com.rideo.persistence.repo.CampusLocationRepository;
import com.rideo.persistence.repo.CommunityRepository;
import com.rideo.serialization.SerializationStore;
import com.rideo.serialization.TripReceipt;
import com.rideo.serialization.UserSettings;
import com.rideo.serialization.WeeklySummary;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Provides administrator governance (campus hubs, platform policies/settings)
 * and user travel contribution analytics with Java Object Serialization support.
 */
public class GovernanceAndAnalyticsService {

    private final CampusLocationRepository locationRepo;
    private final CommunityRepository communityRepo;
    private final JdbcLedgerDao jdbcLedgerDao;
    private final SerializationStore serializationStore;

    /**
     * Constructs a {@link GovernanceAndAnalyticsService}.
     *
     * @param locationRepo campus location repository
     * @param communityRepo settings/community repository
     * @param jdbcLedgerDao JDBC ledger DAO
     * @param serializationStore Java object serialization store
     */
    public GovernanceAndAnalyticsService(CampusLocationRepository locationRepo,
                                         CommunityRepository communityRepo,
                                         JdbcLedgerDao jdbcLedgerDao,
                                         SerializationStore serializationStore) {
        this.locationRepo = locationRepo;
        this.communityRepo = communityRepo;
        this.jdbcLedgerDao = jdbcLedgerDao;
        this.serializationStore = serializationStore;
    }

    /** @return all configured campus and neighborhood locations */
    public List<CampusLocation> getAllLocations() {
        return locationRepo.findAll();
    }

    /** @return active campus and neighborhood locations */
    public List<CampusLocation> getActiveLocations() {
        return locationRepo.findAllActive();
    }

    /**
     * Adds or updates a campus pickup/drop-off location (Admin only).
     *
     * @param admin acting admin
     * @param id existing ID or null for new
     * @param name location name
     * @param zoneCode short zone code
     * @param city city name
     * @param distanceKm distance from main FAST campus
     * @param active active status
     * @return saved location
     */
    public CampusLocation saveLocation(User admin, Long id, String name, String zoneCode,
                                       String city, double distanceKm, boolean active) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new SecurityException("Only administrators can manage campus locations.");
        }
        if (name == null || name.isBlank() || zoneCode == null || zoneCode.isBlank()) {
            throw new IllegalArgumentException("Location name and zone code are required.");
        }
        CampusLocation loc = (id != null)
            ? locationRepo.findById(id).orElse(new CampusLocation())
            : new CampusLocation();
        loc.setName(name.trim());
        loc.setZoneCode(zoneCode.trim().toUpperCase());
        loc.setCity((city == null || city.isBlank()) ? "Lahore" : city.trim());
        loc.setDistanceFromMainKm(Math.max(0.5, distanceKm));
        loc.setActive(active);
        return locationRepo.save(loc);
    }

    /**
     * Deletes a campus location by ID (Admin only).
     *
     * @param admin acting admin
     * @param locationId location ID
     */
    public void deleteLocation(User admin, Long locationId) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new SecurityException("Only administrators can delete campus locations.");
        }
        locationRepo.deleteById(locationId);
    }

    /** @return current global platform settings */
    public PlatformSettings getPlatformSettings() {
        return communityRepo.getSettings();
    }

    /**
     * Updates global platform policies and settings (Admin only).
     *
     * @param admin acting admin
     * @param policy cancellation policy strategy
     * @param costStrategy default cost-sharing strategy
     * @param maxSeats max seats per booking
     * @param requireNuDomain whether nu.edu.pk email domain is enforced
     * @param banner platform announcement text
     * @return saved settings
     */
    public PlatformSettings updatePlatformSettings(User admin, CancellationPolicyType policy,
                                                   CostStrategyType costStrategy, int maxSeats,
                                                   boolean requireNuDomain, String banner) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new SecurityException("Only administrators can modify platform settings.");
        }
        PlatformSettings settings = communityRepo.getSettings();
        settings.setActiveCancellationPolicy(policy);
        settings.setDefaultCostStrategy(costStrategy);
        settings.setMaxSeatsPerBooking(Math.max(1, Math.min(6, maxSeats)));
        settings.setRequireNuEmailDomain(requireNuDomain);
        settings.setAnnouncementBanner(banner == null ? "" : banner.trim());
        return communityRepo.saveSettings(settings);
    }

    /**
     * Computes live travel contribution metrics for a user via JDBC aggregate queries.
     *
     * @param userId user ID
     * @return contribution ledger
     */
    public JdbcLedgerDao.ContributionLedger getContributionLedger(Long userId) {
        return jdbcLedgerDao.computeUserContributionLedger(userId);
    }

    /**
     * Builds and serializes a {@link WeeklySummary} snapshot to disk.
     *
     * @param user target user
     * @return saved weekly summary
     */
    public WeeklySummary exportWeeklySummary(User user) {
        JdbcLedgerDao.ContributionLedger ledger = jdbcLedgerDao.computeUserContributionLedger(user.getId());
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(6);
        WeeklySummary summary = new WeeklySummary(
            user.getId(),
            user.getName(),
            start,
            end,
            ledger.ridesAsPassenger(),
            ledger.ridesAsDriver(),
            ledger.totalSpentPkr(),
            ledger.totalEarnedPkr(),
            ledger.estimatedSavingsPkr(),
            ledger.cancellationFeesPkr()
        );
        serializationStore.saveWeeklySummary(summary);
        return summary;
    }

    /**
     * Restores the last serialized {@link WeeklySummary} for a user.
     *
     * @param userId user ID
     * @return optional restored summary
     */
    public Optional<WeeklySummary> loadSavedWeeklySummary(Long userId) {
        return serializationStore.loadWeeklySummary(userId);
    }

    /**
     * Generates and serializes a {@link TripReceipt} for any booking.
     *
     * @param booking booking record
     * @return saved receipt
     */
    public TripReceipt exportReceipt(Booking booking) {
        TripReceipt receipt = new TripReceipt(
            "RDO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
            booking.getId(),
            booking.getRide().getId(),
            booking.getPassenger().getName(),
            booking.getRide().getDriver().getName(),
            booking.getRide().getOrigin() + " -> " + booking.getRide().getDestination(),
            booking.getPickupPoint(),
            booking.getSeatsRequested(),
            booking.getFareShare(),
            booking.getCancellationFee(),
            booking.getStatus().getLabel(),
            booking.getRide().getCostStrategy().getLabel(),
            booking.getRide().getDepartureTime()
        );
        serializationStore.saveReceipt(receipt);
        return receipt;
    }

    /** @return all serialized trip receipts restored from disk */
    public List<TripReceipt> loadSavedReceipts() {
        return serializationStore.loadAllReceipts();
    }

    /**
     * Restores serialized preferences for a user.
     *
     * @param userId user ID
     * @return restored or default {@link UserSettings}
     */
    public UserSettings loadUserSettings(Long userId) {
        return serializationStore.loadUserSettings(userId);
    }

    /**
     * Persists user preferences via Java Object Serialization.
     *
     * @param settings settings object
     */
    public void saveUserSettings(UserSettings settings) {
        serializationStore.saveUserSettings(settings);
    }
}
