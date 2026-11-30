package com.rideo.service;

import com.rideo.model.*;
import com.rideo.pattern.factory.EntityFactory;
import com.rideo.persistence.repo.CampusLocationRepository;
import com.rideo.persistence.repo.UserRepository;
import java.time.LocalDateTime;

/**
 * Seeds initial FAST-NUCES users, campus hubs, vehicles, rides, bookings,
 * reviews, comments, and a sample dispute if the database is empty.
 */
public final class DataSeeder {

    private DataSeeder() {
    }

    /**
     * Populates realistic demo records on first launch so all 18 features are immediately explorable.
     *
     * @param reg initialized service registry
     */
    public static void seedIfEmpty(ServiceRegistry reg) {
        UserRepository userRepo = reg.userRepo();
        if (userRepo.count() > 0) {
            return;
        }

        // 1. Seed Campus Locations
        CampusLocationRepository locRepo = reg.locationRepo();
        locRepo.save(new CampusLocation("FAST Lahore (Faisal Town)", "FAST-LHR", "Lahore", 0.0));
        locRepo.save(new CampusLocation("Johar Town (Emporium Mall)", "JT-EMP", "Lahore", 6.5));
        locRepo.save(new CampusLocation("DHA Phase 5 (Ring Rd)", "DHA-5", "Lahore", 18.0));
        locRepo.save(new CampusLocation("Model Town (C-Block Gate)", "MT-C", "Lahore", 4.2));
        locRepo.save(new CampusLocation("Bahria Town (Talwar Chowk)", "BT-TC", "Lahore", 22.0));
        locRepo.save(new CampusLocation("Gulberg III (Main Blvd)", "GLB-3", "Lahore", 7.8));
        locRepo.save(new CampusLocation("Wapda Town (Roundabout)", "WT-RB", "Lahore", 9.5));

        // 2. Seed Users (Admin, Drivers, Students/Faculty)
        User admin = userRepo.save(EntityFactory.createUser(
            "Dr. Tariq Mehmood", "admin@nu.edu.pk", "admin123", Role.ADMIN,
            "FAST Lahore", "Campus Transport Office", "+92-321-4001100"));

        User driverAli = userRepo.save(EntityFactory.createUser(
            "Ali Raza", "ali.raza@lhr.nu.edu.pk", "driver123", Role.DRIVER,
            "FAST Lahore", "Computer Science (BSCS)", "+92-301-8841200"));

        User driverSara = userRepo.save(EntityFactory.createUser(
            "Prof. Sara Khan", "sara.khan@lhr.nu.edu.pk", "driver123", Role.DRIVER,
            "FAST Lahore", "Electrical Engineering", "+92-333-4410982"));

        User riderZainab = userRepo.save(EntityFactory.createUser(
            "Zainab Amer", "zainab.amer@lhr.nu.edu.pk", "rider123", Role.RIDER,
            "FAST Lahore", "Software Engineering", "+92-312-9910455"));

        User riderHamza = userRepo.save(EntityFactory.createUser(
            "Hamza Malik", "hamza.malik@lhr.nu.edu.pk", "rider123", Role.RIDER,
            "FAST Lahore", "Data Science", "+92-345-5520190"));

        // 3. Seed Vehicles
        Vehicle civic = reg.vehicles().addVehicle(driverAli, "Honda", "Civic RS", "LEA-4821", "Obsidian Black", 3, true);
        Vehicle swift = reg.vehicles().addVehicle(driverAli, "Suzuki", "Swift GLX", "LEB-3310", "Pearl White", 3, true);
        Vehicle yaris = reg.vehicles().addVehicle(driverSara, "Toyota", "Yaris ATIV", "LER-9014", "Champagne Gold", 3, true);

        // 4. Seed Open & Historical Rides
        Ride ride1 = reg.rides().publishRide(
            driverAli, civic.getId(),
            "Johar Town (Emporium Mall)", "FAST Lahore (Faisal Town)",
            LocalDateTime.now().plusHours(4), 3, 900.0, 8.5,
            CostStrategyType.EQUAL_SPLIT,
            "Leaving from Gate 2 near Emporium food court. Punctual departure!");

        Ride ride2 = reg.rides().publishRide(
            driverSara, yaris.getId(),
            "DHA Phase 5 (Ring Rd)", "FAST Lahore (Faisal Town)",
            LocalDateTime.now().plusHours(6), 3, 1500.0, 18.0,
            CostStrategyType.DISTANCE_WEIGHTED,
            "Route via Ring Road -> Kalma Underpass. Faculty & students welcome.");

        Ride ride3 = reg.rides().publishRide(
            driverAli, swift.getId(),
            "FAST Lahore (Faisal Town)", "Bahria Town (Talwar Chowk)",
            LocalDateTime.now().plusDays(1).withHour(16).withMinute(30), 3, 1650.0, 22.0,
            CostStrategyType.FIXED_SEAT,
            "Evening return after 4:15 PM lab.");

        // 5. Seed Bookings (Accepted, Pending, and Completed ride for Reviews/Receipts)
        Booking b1 = reg.bookings().requestSeats(ride1.getId(), riderZainab, 1, "Shaukat Khanum Signal", 6.0);
        reg.bookings().approveBooking(b1.getId(), driverAli);

        reg.bookings().requestSeats(ride1.getId(), riderHamza, 1, "Allah Hoo Chowk", 4.5);

        // Driver Sara also books a ride with Ali to demonstrate drivers booking other rides
        reg.bookings().requestSeats(ride3.getId(), driverSara, 1, "FAST Main Gate", 18.0);

        // Completed historical ride
        Ride pastRide = reg.rides().publishRide(
            driverSara, yaris.getId(),
            "Model Town (C-Block Gate)", "FAST Lahore (Faisal Town)",
            LocalDateTime.now().plusMinutes(2), 2, 750.0, 6.0,
            CostStrategyType.EQUAL_SPLIT,
            "Morning 8:30 AM commute.");
        Booking pastBooking = reg.bookings().requestSeats(pastRide.getId(), riderZainab, 1, "Model Town Link Rd", 5.0);
        reg.bookings().approveBooking(pastBooking.getId(), driverSara);
        reg.rides().startRide(pastRide.getId(), driverSara.getId());
        reg.rides().completeRide(pastRide.getId(), driverSara.getId());

        // 6. Seed Mutual Reviews (passenger -> driver and driver -> passenger)
        reg.community().submitReview(pastRide.getId(), riderZainab, driverSara.getId(), 5,
            "Very punctual, smooth drive, and clear pickup coordination at Model Town.", false);
        reg.community().submitReview(pastRide.getId(), driverSara, riderZainab.getId(), 5,
            "Polite and right on time at the pickup gate.", true);

        // 7. Seed Comments on Open Ride
        reg.community().postComment(ride1.getId(), riderHamza,
            "Salam Ali! Will you pass by Doctors Hospital signal on the way?");
        reg.community().postComment(ride1.getId(), driverAli,
            "Walaikum Assalam! Yes, I can pick up right outside the pedestrian bridge at 15 mins prior.");

        // 8. Seed Sample Incident for Admin Dispute Queue
        reg.community().reportIncident(ride2.getId(), riderHamza, driverAli.getId(),
            "Pickup Coordination Dispute",
            "Rider waited at alternate gate due to unclear pin drop; requesting policy clarification.");

        // Ensure admin gets a welcome notification
        reg.communityRepo().saveNotification(new NotificationRecord(
            admin,
            "Platform Ready",
            "Rideo campus network initialized with 7 Lahore hubs and active Moderate cancellation policy.",
            "SYSTEM"
        ));
    }
}
