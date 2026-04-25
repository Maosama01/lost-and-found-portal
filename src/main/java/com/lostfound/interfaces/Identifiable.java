package com.lostfound.interfaces;

/**
 * Marker interface for all entities that have a unique integer ID.
 */
public interface Identifiable {
    /**
     * Returns the unique identifier of this entity.
     * @return entity ID
     */
    int getId();
}
