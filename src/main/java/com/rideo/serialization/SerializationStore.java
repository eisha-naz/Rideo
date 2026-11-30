package com.rideo.serialization;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Manages saving and restoring serialized {@link TripReceipt}, {@link WeeklySummary},
 * and {@link UserSettings} objects using standard Java Object Serialization.
 */
public class SerializationStore {

    private final Path baseDir;

    /** Creates a store rooted under {@code ~/.rideo/data}. */
    public SerializationStore() {
        this(Paths.get(System.getProperty("user.home"), ".rideo", "data"));
    }

    /**
     * Creates a store rooted at a custom directory (useful for unit tests).
     *
     * @param baseDir root serialization folder
     */
    public SerializationStore(Path baseDir) {
        this.baseDir = baseDir;
    }

    /**
     * Persists a {@link TripReceipt} as a {@code .ser} file.
     *
     * @param receipt receipt snapshot
     * @return file path written
     */
    public Path saveReceipt(TripReceipt receipt) {
        Path file = baseDir.resolve("receipts")
            .resolve("receipt-" + receipt.getBookingId() + "-" + receipt.getReceiptCode() + ".ser");
        writeObject(file, receipt);
        return file;
    }

    /**
     * Loads all serialized {@link TripReceipt} files from disk, newest first.
     *
     * @return list of restored receipts
     */
    public List<TripReceipt> loadAllReceipts() {
        Path dir = baseDir.resolve("receipts");
        if (!Files.exists(dir)) {
            return List.of();
        }
        List<TripReceipt> list = new ArrayList<>();
        try (Stream<Path> paths = Files.list(dir)) {
            paths.filter(p -> p.toString().endsWith(".ser"))
                .forEach(p -> readObject(p, TripReceipt.class).ifPresent(list::add));
        } catch (IOException e) {
            throw new IllegalStateException("Failed reading receipt directory", e);
        }
        list.sort(Comparator.comparing(TripReceipt::getIssuedAt).reversed());
        return list;
    }

    /**
     * Persists a {@link WeeklySummary} snapshot for a user.
     *
     * @param summary weekly summary
     * @return file path written
     */
    public Path saveWeeklySummary(WeeklySummary summary) {
        Path file = baseDir.resolve("summaries")
            .resolve("summary-user-" + summary.getUserId() + ".ser");
        writeObject(file, summary);
        return file;
    }

    /**
     * Restores the latest {@link WeeklySummary} for a given user if present.
     *
     * @param userId user identifier
     * @return optional restored summary
     */
    public Optional<WeeklySummary> loadWeeklySummary(long userId) {
        Path file = baseDir.resolve("summaries")
            .resolve("summary-user-" + userId + ".ser");
        return Files.exists(file) ? readObject(file, WeeklySummary.class) : Optional.empty();
    }

    /**
     * Persists {@link UserSettings} via Java Object Serialization.
     *
     * @param settings user preferences
     * @return file path written
     */
    public Path saveUserSettings(UserSettings settings) {
        Path file = baseDir.resolve("settings")
            .resolve("settings-user-" + settings.getUserId() + ".ser");
        writeObject(file, settings);
        return file;
    }

    /**
     * Restores {@link UserSettings} for a user, or returns defaults if none saved yet.
     *
     * @param userId user identifier
     * @return restored or default {@link UserSettings}
     */
    public UserSettings loadUserSettings(long userId) {
        Path file = baseDir.resolve("settings")
            .resolve("settings-user-" + userId + ".ser");
        return Files.exists(file)
            ? readObject(file, UserSettings.class).orElseGet(() -> new UserSettings(userId))
            : new UserSettings(userId);
    }

    private void writeObject(Path target, Serializable object) {
        try {
            Files.createDirectories(target.getParent());
            try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(target))) {
                oos.writeObject(object);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed serializing " + object.getClass().getSimpleName(), e);
        }
    }

    private <T> Optional<T> readObject(Path source, Class<T> type) {
        try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(source))) {
            Object obj = ois.readObject();
            if (type.isInstance(obj)) {
                return Optional.of(type.cast(obj));
            }
            return Optional.empty();
        } catch (IOException | ClassNotFoundException e) {
            return Optional.empty();
        }
    }
}
