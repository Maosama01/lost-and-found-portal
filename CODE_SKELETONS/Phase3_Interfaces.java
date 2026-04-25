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

// ─────────────────────────────────────────────────────────────────
package com.lostfound.interfaces;

/**
 * Functional interface for computing similarity between two objects.
 *
 * @param <T> type of objects to compare (e.g., Post)
 * @param <S> type of similarity result (e.g., Double)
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
     * Returns true if the score meets the minimum match threshold.
     * @param score similarity score
     * @return true if valid match
     */
    default boolean isValidMatch(S score) {
        return ((Double) score) >= 65.0;
    }
}

// ─────────────────────────────────────────────────────────────────
package com.lostfound.interfaces;

import com.lostfound.model.Match;
import com.lostfound.model.Message;

/**
 * Interface for objects that can receive match and message notifications.
 */
public interface Notifiable {
    /**
     * Called when a new potential match is found for this user's post.
     * @param match the new match
     */
    void onMatchFound(Match match);

    /**
     * Called when a new message is received.
     * @param message the incoming message
     */
    void onMessageReceived(Message message);

    /**
     * Called when any post activity occurs (view, status change, etc.).
     * @param activity description of the activity
     */
    void onPostActivity(String activity);
}

// ─────────────────────────────────────────────────────────────────
package com.lostfound.interfaces;

import java.util.Comparator;
import java.util.List;

/**
 * Generic search and filter interface for repositories/services.
 *
 * @param <T> type of entity to search
 */
public interface Searchable<T> {
    /**
     * Full-text search by keyword.
     * @param keyword search term
     * @return list of matching entities
     */
    List<T> search(String keyword);

    /**
     * Filter entities by category.
     * @param category the category string
     * @return filtered list
     */
    List<T> filterByCategory(String category);

    /**
     * Sort entities using a comparator.
     * @param comparator sorting comparator
     * @return sorted list
     */
    List<T> sortBy(Comparator<T> comparator);
}

// ─────────────────────────────────────────────────────────────────
package com.lostfound.interfaces;

import java.io.IOException;

/**
 * Interface for entities that can export their data to file formats.
 */
public interface Exportable {
    /**
     * Exports data to a CSV file.
     * Uses FileWriter + BufferedWriter.
     * @param filePath absolute path for output file
     * @throws IOException on file write failure
     */
    void exportToCSV(String filePath) throws IOException;

    /**
     * Exports data to a PDF-style text report.
     * Uses FileOutputStream + PrintStream.
     * @param filePath absolute path for output file
     * @throws IOException on file write failure
     */
    void exportToPDF(String filePath) throws IOException;
}

// ─────────────────────────────────────────────────────────────────
package com.lostfound.interfaces;

import com.lostfound.model.Match;

/**
 * Observer interface for the MatchingEngine.
 * Implement this to be notified when matches are generated.
 */
public interface MatchingListener {
    /**
     * Called when the matching engine generates a new match.
     * @param match the newly created match
     */
    void onMatchGenerated(Match match);

    /**
     * Called when the matching engine finishes processing the queue.
     * @param matchesGenerated number of matches generated in this cycle
     */
    void onMatchingComplete(int matchesGenerated);
}
