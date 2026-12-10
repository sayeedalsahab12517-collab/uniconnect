package com.uniconnect.interfaces;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Storage abstraction for one entity type. Services depend on this interface, not on JDBC.
 *
 * @param <T> entity type, must have an id
 */
// OOP[Design Patterns]: Repository/DAO pattern hides how entities are stored
// OOP[SOLID]: DIP - services depend on this abstraction and receive an implementation by constructor injection
public interface Repository<T extends Identifiable> {

    /**
     * Inserts or updates an entity.
     *
     * @param entity the entity
     * @return the saved entity (with its id set)
     */
    T save(T entity);

    /**
     * Finds an entity by id.
     *
     * @param id the id
     * @return the entity or empty
     */
    Optional<T> findById(long id);

    /**
     * Returns all entities.
     *
     * @return a list, possibly empty
     */
    List<T> findAll();

    /**
     * Deletes by id.
     *
     * @param id the id
     * @return {@code true} when something was deleted
     */
    boolean deleteById(long id);

    /**
     * Tells whether an entity exists.
     *
     * @param id the id
     * @return {@code true} when found
     */
    default boolean existsById(long id) {
        return findById(id).isPresent();
    }

    /**
     * Counts all entities.
     *
     * @return the number of entities
     */
    default long count() {
        return findAll().size();
    }

    /**
     * Builds a lookup map from id to entity.
     *
     * @param items the entities
     * @param <E>   entity type
     * @return map in iteration order
     */
    static <E extends Identifiable> Map<Long, E> indexById(Collection<E> items) {
        Map<Long, E> index = new LinkedHashMap<>();
        for (E item : items) {
            index.put(item.getId(), item);
        }
        return index;
    }
}
