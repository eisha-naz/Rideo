package com.rideo.persistence.repo.impl.file;

import com.rideo.model.Booking;
import com.rideo.persistence.file.FileStore;
import com.rideo.persistence.repo.BookingRepository;
import java.util.List;
import java.util.Optional;

/**
 * File-based implementation of {@link BookingRepository}. Uses Java serialization
 * instead of SQL/Hibernate — no database required.
 */
public class FileBookingRepository implements BookingRepository {

    @Override
    public Booking save(Booking booking) {
        if (booking.getId() == null) {
            booking.setId(FileStore.nextId(Booking.class));
        }
        FileStore.save(Booking.class, booking);
        return booking;
    }

    @Override
    public Optional<Booking> findById(Long id) {
        return FileStore.findById(Booking.class, id);
    }

    @Override
    public List<Booking> findByRideId(Long rideId) {
        return FileStore.findAll(Booking.class).stream()
                .filter(b -> b.getRide() != null && b.getRide().getId() != null
                        && b.getRide().getId().equals(rideId))
                .toList();
    }

    @Override
    public List<Booking> findByPassengerId(Long passengerId) {
        return FileStore.findAll(Booking.class).stream()
                .filter(b -> b.getPassenger() != null && b.getPassenger().getId() != null
                        && b.getPassenger().getId().equals(passengerId))
                .toList();
    }

    @Override
    public List<Booking> findPendingForDriver(Long driverId) {
        return FileStore.findAll(Booking.class).stream()
                .filter(b -> b.getRide() != null && b.getRide().getDriver() != null
                        && b.getRide().getDriver().getId() != null
                        && b.getRide().getDriver().getId().equals(driverId))
                .filter(b -> "REQUESTED".equals(String.valueOf(b.getStatus())))
                .toList();
    }

    @Override
    public List<Booking> findAll() {
        return FileStore.findAll(Booking.class);
    }
}