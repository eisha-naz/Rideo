package com.rideo.persistence;

import com.rideo.model.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

/**
 * Singleton provider for the shared Hibernate {@link SessionFactory} and SQLite JDBC URL.
 */
public final class HibernateUtil {

    private static volatile SessionFactory sessionFactory;
    private static volatile String jdbcUrl = defaultJdbcUrl();

    private HibernateUtil() {
    }

    private static String defaultJdbcUrl() {
        Path dir = Paths.get(System.getProperty("user.home"), ".rideo");
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new IllegalStateException("Could not create .rideo data directory", e);
        }
        return "jdbc:sqlite:" + dir.resolve("rideo.db").toAbsolutePath()
            + "?journal_mode=WAL&busy_timeout=15000";
    }

    /**
     * Reconfigures the database URL (typically for isolated JUnit test runs) and resets any open factory.
     *
     * @param newJdbcUrl SQLite JDBC connection URL
     */
    public static synchronized void configure(String newJdbcUrl) {
        shutdown();
        jdbcUrl = (newJdbcUrl == null || newJdbcUrl.isBlank()) ? defaultJdbcUrl() : newJdbcUrl;
    }

    /**
     * Returns the currently active JDBC connection URL.
     *
     * @return SQLite JDBC URL
     */
    public static String getJdbcUrl() {
        return jdbcUrl;
    }

    /**
     * Returns the singleton Hibernate {@link SessionFactory}, initializing it lazily on first access.
     *
     * @return active {@link SessionFactory}
     */
    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            synchronized (HibernateUtil.class) {
                if (sessionFactory == null) {
                    sessionFactory = buildSessionFactory();
                }
            }
        }
        return sessionFactory;
    }

    private static SessionFactory buildSessionFactory() {
        Configuration cfg = new Configuration();
        cfg.configure("hibernate.cfg.xml");
        cfg.setProperty("hibernate.connection.url", jdbcUrl);
        cfg.addAnnotatedClass(User.class);
        cfg.addAnnotatedClass(Vehicle.class);
        cfg.addAnnotatedClass(CampusLocation.class);
        cfg.addAnnotatedClass(Ride.class);
        cfg.addAnnotatedClass(Booking.class);
        cfg.addAnnotatedClass(Review.class);
        cfg.addAnnotatedClass(RideComment.class);
        cfg.addAnnotatedClass(Incident.class);
        cfg.addAnnotatedClass(NotificationRecord.class);
        cfg.addAnnotatedClass(PlatformSettings.class);
        return cfg.buildSessionFactory();
    }

    /**
     * Closes the singleton {@link SessionFactory} if open.
     */
    public static synchronized void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }
}
