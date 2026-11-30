package com.rideo.persistence.repo.impl;

import com.rideo.model.Vehicle;
import com.rideo.persistence.repo.HibernateBaseRepository;
import com.rideo.persistence.repo.VehicleRepository;
import java.util.List;
import java.util.Optional;

/**
 * Hibernate ORM implementation of {@link VehicleRepository}.
 */
public class HibernateVehicleRepository extends HibernateBaseRepository implements VehicleRepository {

    @Override
    public Vehicle save(Vehicle vehicle) {
        return inTransaction(session -> session.merge(vehicle));
    }

    @Override
    public Optional<Vehicle> findById(Long id) {
        return inSession(session -> Optional.ofNullable(session.get(Vehicle.class, id)));
    }

    @Override
    public List<Vehicle> findByOwnerId(Long ownerId) {
        return inSession(session -> session.createQuery(
                "FROM Vehicle v WHERE v.owner.id = :ownerId ORDER BY v.id DESC", Vehicle.class)
            .setParameter("ownerId", ownerId)
            .list());
    }

    @Override
    public void deleteById(Long id) {
        executeVoid(session -> {
            Vehicle v = session.get(Vehicle.class, id);
            if (v != null) {
                // Detach from historical rides before removing the vehicle record
                session.createMutationQuery("UPDATE Ride r SET r.vehicle = null WHERE r.vehicle.id = :vid")
                    .setParameter("vid", id)
                    .executeUpdate();
                session.remove(v);
            }
        });
    }
}
