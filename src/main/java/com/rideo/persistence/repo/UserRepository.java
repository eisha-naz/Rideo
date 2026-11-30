package com.rideo.persistence.repo;

import com.rideo.model.User;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for {@link User} accounts.
 */
public interface UserRepository {
    User save(User user);
    Optional<User> findById(Long id);
    Optional<User> findByEmail(String email);
    List<User> findAll();
    long count();
}
