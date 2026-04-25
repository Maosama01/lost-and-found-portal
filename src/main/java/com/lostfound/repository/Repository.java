package com.lostfound.repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Generic abstract repository providing common CRUD operations and
 * lambda-based filtering and sorting via the Stream API.
 *
 * @param <T> the entity type managed by this repository
 */
public abstract class Repository<T> {

    /** In-memory cache of entities (populated from the database on load). */
    protected List<T> items = new ArrayList<>();

    /**
     * Saves a new entity to the database and adds it to the in-memory cache.
     * @param entity the entity to save
     */
    public abstract void save(T entity);

    /**
     * Updates an existing entity in the database and refreshes the cache.
     * @param entity the entity with updated fields
     */
    public abstract void update(T entity);

    /**
     * Finds an entity by its integer ID.
     * @param id the entity ID
     * @return Optional containing the entity, or empty if not found
     */
    public abstract Optional<T> findById(int id);

    /**
     * Returns all entities managed by this repository.
     * @return list of all entities
     */
    public List<T> findAll() {
        return new ArrayList<>(items);
    }

    /**
     * Deletes an entity by its ID.
     * @param id the entity ID to delete
     * @return true if the entity was found and deleted
     */
    public abstract boolean delete(int id);

    /**
     * Filters entities using a lambda predicate.
     * Example: {@code repo.filterBy(p -> p.getPostStatus() == PostStatus.ACTIVE)}
     * @param predicate the filter condition
     * @return list of entities matching the predicate
     */
    public List<T> filterBy(Predicate<T> predicate) {
        return items.stream()
                .filter(predicate)
                .collect(Collectors.toList());
    }

    /**
     * Sorts entities using a lambda comparator.
     * Example: {@code repo.sortBy((a, b) -> a.getTitle().compareTo(b.getTitle()))}
     * @param comparator the sort order
     * @return sorted list of all entities
     */
    public List<T> sortBy(Comparator<T> comparator) {
        return items.stream()
                .sorted(comparator)
                .collect(Collectors.toList());
    }

    /**
     * Returns the number of entities in this repository.
     * @return count of entities
     */
    public long count() {
        return items.size();
    }
}
