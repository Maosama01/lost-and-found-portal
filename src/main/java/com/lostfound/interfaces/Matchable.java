package com.lostfound.interfaces;

/**
 * Functional interface for computing a similarity score between two objects.
 *
 * @param <T> type of objects to compare (e.g., Post)
 * @param <S> return type of the similarity score (e.g., Double)
 */
@FunctionalInterface
public interface Matchable<T, S> {

    /**
     * Calculates a similarity score between two objects.
     * @param obj1 first object
     * @param obj2 second object
     * @return similarity score
     */
    S calculateSimilarity(T obj1, T obj2);

    /**
     * Returns true if the given score meets the minimum match threshold (65%).
     * @param score the similarity score to evaluate
     * @return true if the score qualifies as a valid match
     */
    default boolean isValidMatch(S score) {
        return ((Double) score) >= 65.0;
    }
}
