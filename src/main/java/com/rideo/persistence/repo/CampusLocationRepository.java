package com.rideo.persistence.repo;

import com.rideo.model.CampusLocation;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for {@link CampusLocation} hubs managed by administrators.
 */
public interface CampusLocationRepository {
    CampusLocation save(CampusLocation location);
    Optional<CampusLocation> findById(Long id);
    List<CampusLocation> findAll();
    List<CampusLocation> findAllActive();
    void deleteById(Long id);
}
