package com.rideo.persistence.repo.impl;

import com.rideo.model.Ride;
import com.rideo.model.RideStatus;
import com.rideo.persistence.repo.HibernateBaseRepository;
import com.rideo.persistence.repo.RideRepository;
import java.util.List;
import java.util.Optional;

/**
 * Hibernate ORM implementation of {@link RideRepository}.
 */
public class HibernateRideRepository extends HibernateBaseRepository implements RideRepository {

    @Override
    public Ride save(Ride ride) {
        return inTransaction(session -> session.merge(ride));
    }

    @Override
    public Optional<Ride> findById(Long id) {
        return inSession(session -> Optional.ofNullable(session.get(Ride.class, id)));
    }

    @Override
    public List<Ride> findAll() {
        return inSession(session -> session.createQuery(
            "FROM Ride r ORDER BY r.departureTime ASC", Ride.class).list());
    }

    @Override
    public List<Ride> findByDriverId(Long driverId) {
        return inSession(session -> session.createQuery(
                "FROM Ride r WHERE r.driver.id = :driverId ORDER BY r.departureTime DESC", Ride.class)
            .setParameter("driverId", driverId)
            .list());
    }

    @Override
    public List<Ride> searchOpenRides(String originFilter, String destinationFilter,
                                      int minSeats, double maxFare) {
        return inSession(session -> {
            StringBuilder hql = new StringBuilder(
                "FROM Ride r WHERE r.status IN (:openStatuses) AND r.availableSeats >= :minSeats ");
            if (originFilter != null && !originFilter.isBlank()) {
                hql.append("AND lower(r.origin) LIKE :origin ");
            }
            if (destinationFilter != null && !destinationFilter.isBlank()) {
                hql.append("AND lower(r.destination) LIKE :dest ");
            }
            if (maxFare > 0) {
                hql.append("AND (r.totalCost / CASE WHEN r.totalSeats > 0 THEN r.totalSeats ELSE 1 END) <= :maxFare ");
            }
            hql.append("ORDER BY r.departureTime ASC");

            var query = session.createQuery(hql.toString(), Ride.class)
                .setParameter("openStatuses", List.of(RideStatus.REQUESTED, RideStatus.ACCEPTED))
                .setParameter("minSeats", Math.max(1, minSeats));
            if (originFilter != null && !originFilter.isBlank()) {
                query.setParameter("origin", "%" + originFilter.trim().toLowerCase() + "%");
            }
            if (destinationFilter != null && !destinationFilter.isBlank()) {
                query.setParameter("dest", "%" + destinationFilter.trim().toLowerCase() + "%");
            }
            if (maxFare > 0) {
                query.setParameter("maxFare", maxFare);
            }
            return query.list();
        });
    }

    @Override
    public void deleteById(Long id) {
        executeVoid(session -> {
            Ride r = session.get(Ride.class, id);
            if (r != null) {
                session.createMutationQuery("DELETE FROM RideComment c WHERE c.ride.id = :rid")
                    .setParameter("rid", id).executeUpdate();
                session.createMutationQuery("DELETE FROM Review rev WHERE rev.ride.id = :rid")
                    .setParameter("rid", id).executeUpdate();
                session.createMutationQuery("UPDATE Incident inc SET inc.ride = null WHERE inc.ride.id = :rid")
                    .setParameter("rid", id).executeUpdate();
                session.createMutationQuery("DELETE FROM Booking b WHERE b.ride.id = :rid")
                    .setParameter("rid", id).executeUpdate();
                session.remove(r);
            }
        });
    }
}
