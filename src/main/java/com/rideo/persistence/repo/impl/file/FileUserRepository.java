package com.rideo.persistence.repo.impl.file;

import com.rideo.model.User;
import com.rideo.persistence.file.FileStore;
import com.rideo.persistence.repo.UserRepository;
import java.util.List;
import java.util.Optional;

/**
 * File-based implementation of {@link UserRepository}. Uses Java serialization
 * instead of SQL/Hibernate — no database required.
 */
public class FileUserRepository implements UserRepository {

    @Override
    public User save(User user) {
        if (user.getId() == null) {
            user.setId(FileStore.nextId(User.class));
        }
        FileStore.save(User.class, user);
        return user;
    }

    @Override
    public Optional<User> findById(Long id) {
        return FileStore.findById(User.class, id);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        if (email == null) return Optional.empty();
        String target = email.trim().toLowerCase();
        return FileStore.findAll(User.class).stream()
                .filter(u -> u.getEmail() != null && u.getEmail().trim().toLowerCase().equals(target))
                .findFirst();
    }

    @Override
    public List<User> findAll() {
        return FileStore.findAll(User.class);
    }

    @Override
    public long count() {
        return FileStore.count(User.class);
    }
}