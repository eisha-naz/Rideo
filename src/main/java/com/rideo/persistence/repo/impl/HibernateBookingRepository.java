package com.rideo.persistence.repo.impl;

import com.rideo.model.Booking;
import com.rideo.model.BookingStatus;
import com.rideo.persistence.repo.BookingRepository;
import com.rideo.persistence.repo.HibernateBaseRepository;
import java.util.List;
import java.util.Optional;

/**
 * Hibernate ORM implementation of {@link BookingRepository}.
 */
public class HibernateBookingRepository extends HibernateBaseRepository implements BookingRepository {

    @Override
    public Booking save(Booking booking) {
        return inTransaction(session -> session.merge(booking));
    }

    @Override
    public Optional<Booking> findById(Long id) {
        return inSession(session -> Optional.ofNullable(session.get(Booking.class, id)));
    }

    @Override
    public List<Booking> findByRideId(Long rideId) {
        return inSession(session -> session.createQuery(
                "FROM Booking b WHERE b.ride.id = :rideId ORDER BY b.requestedAt DESC", Booking.class)
            .setParameter("rideId", rideId)
            .list());
    }

    @Override
    public List<Booking> findByPassengerId(Long passengerId) {
        return inSession(session -> session.createQuery(
                "FROM Booking b WHERE b.passenger.id = :pid ORDER BY b.requestedAt DESC", Booking.class)
            .setParameter("pid", passengerId)
            .list());
    }

    @Override
    public List<Booking> findPendingForDriver(Long driverId) {
        return inSession(session -> session.createQuery(
                "FROM Booking b WHERE b.ride.driver.id = :did AND b.status = :st ORDER BY b.requestedAt ASC",
                Booking.class)
            .setParameter("did", driverId)
            .setParameter("st", BookingStatus.REQUESTED)
            .list());
    }

    @Override
    public List<Booking> findAll() {
        return inSession(session -> session.createQuery(
            "FROM Booking b ORDER BY b.requestedAt DESC", Booking.class).list());
    }
}
