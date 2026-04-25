package com.lostfound.interfaces;

import com.lostfound.model.Match;

/**
 * Observer interface for the MatchingEngine.
 * Implement this interface to receive callbacks when matches are generated.
 */
public interface MatchingListener {

    /**
     * Called when the matching engine creates a new match.
     * Implementations should use SwingUtilities.invokeLater() for any GUI updates.
     * @param match the newly created match
     */
    void onMatchGenerated(Match match);

    /**
     * Called when the matching engine completes processing a queue cycle.
     * @param matchesGenerated number of matches created in this cycle
     */
    void onMatchingComplete(int matchesGenerated);
}
