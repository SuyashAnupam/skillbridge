package com.skillbridge.repository;

import com.skillbridge.model.BaseEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * A generic repository that keeps entities in a HashMap (fast look-up by id) and mirrors
 * every change to its own JSON file.
 *
 * Ids stay unique after a restart because the next id is computed from the highest id
 * found in the file when the repository is loaded.
 */
public class JsonFileRepository<T extends BaseEntity> implements Repository<T> {

    private final FileStorageManager storage;
    private final String fileName;
    private final Map<Long, T> items = new LinkedHashMap<>(); // keeps insertion order
    private long nextId = 1;

    public JsonFileRepository(FileStorageManager storage, String fileName, Class<T> type) {
        this.storage = storage;
        this.fileName = fileName;
        for (T item : storage.readList(fileName, type)) {
            items.put(item.getId(), item);
            nextId = Math.max(nextId, item.getId() + 1);
        }
    }

    @Override
    public synchronized T save(T entity) {
        if (entity.isNew()) {
            entity.assignId(nextId++);
        }
        items.put(entity.getId(), entity);
        persist();
        return entity;
    }

    @Override
    public synchronized Optional<T> findById(long id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public synchronized List<T> findAll() {
        return new ArrayList<>(items.values()); // a copy, so callers cannot change our map
    }

    @Override
    public synchronized List<T> findWhere(Predicate<T> condition) {
        List<T> result = new ArrayList<>();
        for (T item : items.values()) {
            if (condition.test(item)) {
                result.add(item);
            }
        }
        return result;
    }

    @Override
    public synchronized boolean deleteById(long id) {
        boolean removed = items.remove(id) != null;
        if (removed) {
            persist();
        }
        return removed;
    }

    @Override
    public synchronized int count() {
        return items.size();
    }

    private void persist() {
        storage.writeList(fileName, new ArrayList<>(items.values()));
    }
}
