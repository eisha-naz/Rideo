package com.rideo.persistence.repo.impl.file;

import com.rideo.model.CampusLocation;
import com.rideo.persistence.file.FileStore;
import com.rideo.persistence.repo.CampusLocationRepository;
import java.util.List;
import java.util.Optional;

/**
 * File-based implementation of {@link CampusLocationRepository}. Uses Java serialization
 * instead of SQL/Hibernate — no database required.
 */
public class FileCampusLocationRepository implements CampusLocationRepository {

    @Override
    public CampusLocation save(CampusLocation location) {
        if (location.getId() == null) {
            location.setId(FileStore.nextId(CampusLocation.class));
        }
        FileStore.save(CampusLocation.class, location);
        return location;
    }

    @Override
    public Optional<CampusLocation> findById(Long id) {
        return FileStore.findById(CampusLocation.class, id);
    }

    @Override
    public List<CampusLocation> findAll() {
        return FileStore.findAll(CampusLocation.class);
    }

    @Override
    public List<CampusLocation> findAllActive() {
        return FileStore.findAll(CampusLocation.class).stream()
                .filter(CampusLocation::isActive)
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        FileStore.deleteById(CampusLocation.class, id);
    }
}