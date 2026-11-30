package com.rideo.persistence.file;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Simple file-based storage using Java's built-in serialization. Each entity
 * type is stored in its own .dat file under the .rideo/data directory. No SQL,
 * no Hibernate, no external dependencies required.
 */
public final class FileStore {

    private static final Path DATA_DIR;
    private static final Map<String, List<Object>> cache = new HashMap<>();
    private static final Map<String, Long> idCounters = new HashMap<>();

    static {
        String home = System.getProperty("user.home");
        DATA_DIR = Paths.get(home, ".rideo", "data");
        try {
            Files.createDirectories(DATA_DIR);
        } catch (IOException e) {
            throw new IllegalStateException("Could not create data directory: " + DATA_DIR, e);
        }
    }

    private static String fileName(Class<?> type) {
        return type.getSimpleName() + ".dat";
    }

    @SuppressWarnings("unchecked")
    private static <T> List<T> loadList(Class<T> type) {
        String key = type.getName();
        if (cache.containsKey(key)) {
            return (List<T>) cache.get(key);
        }
        Path file = DATA_DIR.resolve(fileName(type));
        List<T> list = new ArrayList<>();
        if (Files.exists(file)) {
            try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(file))) {
                Object obj = ois.readObject();
                if (obj instanceof List<?>) {
                    list = (List<T>) obj;
                }
            } catch (IOException | ClassNotFoundException e) {
                System.err.println("Warning: could not load " + file + ": " + e.getMessage());
            }
        }
        cache.put(key, new ArrayList<>(list));
        return list;
    }

    public static <T> void saveList(Class<T> type, List<T> list) {
        String key = type.getName();
        cache.put(key, new ArrayList<>(list));
        Path file = DATA_DIR.resolve(fileName(type));
        try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(file))) {
            oos.writeObject(new ArrayList<>(list));
        } catch (IOException e) {
            System.err.println("Warning: could not save " + file + ": " + e.getMessage());
        }
    }

    public static <T extends Identifiable> long nextId(Class<T> type) {
        String key = type.getName();
        long current = idCounters.getOrDefault(key, 0L);
        if (current == 0) {
            List<T> list = loadList(type);
            for (T item : list) {
                long id = item.getId();
                if (id > current) {
                    current = id;
                }
            }
            idCounters.put(key, current);
        }
        return ++current;
    }

    public static <T extends Identifiable> void save(Class<T> type, T item) {
        List<T> list = loadList(type);
        // Remove existing if updating by id
        list.removeIf(i -> i.getId() != null && i.getId().equals(item.getId()));
        list.add(item);
        saveList(type, list);
    }

    public static <T extends Identifiable> Optional<T> findById(Class<T> type, Long id) {
        List<T> list = loadList(type);
        return list.stream()
                .filter(i -> i.getId() != null && i.getId().equals(id))
                .findFirst();
    }

    public static <T extends Identifiable> List<T> findAll(Class<T> type) {
        return new ArrayList<>(loadList(type));
    }

    public static <T extends Identifiable> void deleteById(Class<T> type, Long id) {
        List<T> list = loadList(type);
        List<T> filtered = new ArrayList<>();
        for (T item : list) {
            if (!(item.getId() != null && item.getId().equals(id))) {
                filtered.add(item);
            }
        }
        saveList(type, filtered);
    }

    public static <T extends Identifiable> long count(Class<T> type) {
        return loadList(type).size();
    }

    public static void clearAll() {
        cache.clear();
        idCounters.clear();
        try {
            Files.walk(DATA_DIR)
                    .filter(Files::isRegularFile)
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }
}
