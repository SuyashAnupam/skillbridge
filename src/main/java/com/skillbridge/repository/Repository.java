package com.skillbridge.repository;

import com.skillbridge.model.BaseEntity;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Generic storage abstraction. Services depend on this interface, not on how data is saved,
 * so the file-based implementation could be swapped for a database later.
 *
 * @param <T> any entity type that extends BaseEntity
 */
public interface Repository<T extends BaseEntity> {

    /** Inserts (assigning a new id) or updates the entity, then persists it. */
    T save(T entity);

    Optional<T> findById(long id);

    List<T> findAll();

    List<T> findWhere(Predicate<T> condition);

    boolean deleteById(long id);

    int count();
}
