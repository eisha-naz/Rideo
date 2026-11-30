package com.rideo.service;

import com.rideo.model.PlatformSettings;
import com.rideo.model.Role;
import com.rideo.model.User;
import com.rideo.pattern.factory.EntityFactory;
import com.rideo.persistence.repo.CommunityRepository;
import com.rideo.persistence.repo.UserRepository;
import java.util.List;
import java.util.Optional;

/**
 * Handles user registration, authentication, and administrator account status management.
 */
public class AuthService {

    private final UserRepository userRepo;
    private final CommunityRepository communityRepo;

    /**
     * Constructs an {@link AuthService} with required repositories.
     *
     * @param userRepo user repository
     * @param communityRepo community/settings repository
     */
    public AuthService(UserRepository userRepo, CommunityRepository communityRepo) {
        this.userRepo = userRepo;
        this.communityRepo = communityRepo;
    }

    /**
     * Registers a new user account after validating institutional email and uniqueness.
     *
     * @param name full name
     * @param email institutional email
     * @param password raw password (minimum 6 chars)
     * @param role requested role ({@link Role#RIDER} or {@link Role#DRIVER})
     * @param campus campus name
     * @param department department name
     * @param phone phone number
     * @return newly persisted {@link User}
     */
    public User register(String name, String email, String password, Role role,
                         String campus, String department, String phone) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }
        String normalized = email.trim().toLowerCase();
        PlatformSettings settings = communityRepo.getSettings();
        if (settings.isRequireNuEmailDomain() && !normalized.endsWith("nu.edu.pk")) {
            throw new IllegalArgumentException("Please use an official @nu.edu.pk or @lhr.nu.edu.pk email.");
        }
        if (userRepo.findByEmail(normalized).isPresent()) {
            throw new IllegalArgumentException("An account with that email already exists.");
        }
        Role safeRole = (role == Role.ADMIN) ? Role.RIDER : role;
        User user = EntityFactory.createUser(name, normalized, password, safeRole, campus, department, phone);
        return userRepo.save(user);
    }

    /**
     * Authenticates a user by email and password.
     *
     * @param email account email
     * @param password account password
     * @return authenticated {@link User} if valid and active, otherwise empty
     */
    public Optional<User> login(String email, String password) {
        if (email == null || password == null) {
            return Optional.empty();
        }
        return userRepo.findByEmail(email)
            .filter(u -> u.isActive() && u.getPassword().equals(password));
    }

    /**
     * Retrieves all registered platform users.
     *
     * @return list of users
     */
    public List<User> listAllUsers() {
        return userRepo.findAll();
    }

    /**
     * Refreshes a user entity from the database.
     *
     * @param userId user ID
     * @return latest user record
     */
    public Optional<User> findById(Long userId) {
        return userRepo.findById(userId);
    }

    /**
     * Toggles whether a non-admin account is active or suspended.
     *
     * @param admin acting administrator
     * @param targetUserId user ID to update
     * @return updated user
     */
    public User toggleUserActive(User admin, Long targetUserId) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new SecurityException("Only administrators can suspend or activate users.");
        }
        User target = userRepo.findById(targetUserId)
            .orElseThrow(() -> new IllegalArgumentException("User not found."));
        if (target.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException("Administrator accounts cannot be suspended here.");
        }
        target.setActive(!target.isActive());
        return userRepo.save(target);
    }
}
