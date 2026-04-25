package com.lostfound.interfaces;

import java.util.Comparator;
import java.util.List;

/**
 * Generic search and filter interface for data layers.
 *
 * @param <T> the type of entity to search
 */
public interface Searchable<T> {

    /**
     * Full-text search by keyword.
     * @param keyword the search term
     * @return list of matching entities
     */
    List<T> search(String keyword);

    /**
     * Filter entities by their category field.
     * @param category the category string (e.g., "Electronics")
     * @return filtered list
     */
    List<T> filterByCategory(String category);

    /**
     * Sort entities using the provided comparator.
     * @param comparator defines the sort order
     * @return sorted list
     */
    List<T> sortBy(Comparator<T> comparator);
}
