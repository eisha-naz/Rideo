package com.rideo.persistence.repo.impl;

import com.rideo.model.CampusLocation;
import com.rideo.persistence.repo.CampusLocationRepository;
import com.rideo.persistence.repo.HibernateBaseRepository;
import java.util.List;
import java.util.Optional;

/**
 * Hibernate ORM implementation of {@link CampusLocationRepository}.
 */
public class HibernateCampusLocationRepository extends HibernateBaseRepository implements CampusLocationRepository {

    @Override
    public CampusLocation save(CampusLocation location) {
        return inTransaction(session -> session.merge(location));
    }

    @Override
    public Optional<CampusLocation> findById(Long id) {
        return inSession(session -> Optional.ofNullable(session.get(CampusLocation.class, id)));
    }

    @Override
    public List<CampusLocation> findAll() {
        return inSession(session -> session.createQuery(
            "FROM CampusLocation c ORDER BY c.name ASC", CampusLocation.class).list());
    }

    @Override
    public List<CampusLocation> findAllActive() {
        return inSession(session -> session.createQuery(
            "FROM CampusLocation c WHERE c.active = true ORDER BY c.name ASC", CampusLocation.class).list());
    }

    @Override
    public void deleteById(Long id) {
        executeVoid(session -> {
            CampusLocation c = session.get(CampusLocation.class, id);
            if (c != null) {
                session.remove(c);
            }
        });
    }
}
