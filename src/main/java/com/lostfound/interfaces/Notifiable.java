package com.lostfound.interfaces;

import com.lostfound.model.Match;
import com.lostfound.model.Message;

/**
 * Interface for objects that can receive real-time match and message notifications.
 */
public interface Notifiable {

    /**
     * Called when a potential match is found for this user's post.
     * @param match the newly created match
     */
    void onMatchFound(Match match);

    /**
     * Called when a new direct message is received.
     * @param message the incoming message
     */
    void onMessageReceived(Message message);

    /**
     * Called when any post activity occurs (view, status change, etc.).
     * @param activity human-readable description of the activity
     */
    void onPostActivity(String activity);
}
