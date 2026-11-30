package com.rideo.util;

import com.rideo.model.User;
import com.rideo.service.ServiceRegistry;

/**
 * Holds the currently authenticated user session.
 */
public final class Session {

    private static User current;

    private Session() {
    }

    /**
     * Sets the active logged-in user and loads their serialized animation preference.
     *
     * @param u authenticated user or null on logout
     */
    public static void set(User u) {
        current = u;
        if (u != null) {
            var prefs = ServiceRegistry.get().governance().loadUserSettings(u.getId());
            Anim.setAnimationsEnabled(prefs.isAnimationsEnabled());
        } else {
            Anim.setAnimationsEnabled(true);
        }
    }

    /**
     * Returns the currently logged-in user.
     *
     * @return active {@link User} or null
     */
    public static User get() {
        return current;
    }

    /**
     * Reloads the current user from the database so updated ratings/status reflect immediately.
     *
     * @return refreshed {@link User}
     */
    public static User refresh() {
        if (current != null && current.getId() != null) {
            ServiceRegistry.get().auth().findById(current.getId()).ifPresent(u -> current = u);
        }
        return current;
    }
}
