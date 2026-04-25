package com.lostfound.model;

import com.lostfound.interfaces.Identifiable;
import com.lostfound.model.enums.NotificationType;

import java.time.LocalDateTime;

/**
 * Represents an in-app notification sent to a user.
 */
public class Notification implements Identifiable {

    private int              notificationId;
    private User             recipient;
    private Match            match;           // may be null for SYSTEM notifications
    private NotificationType notifType;
    private String           title;
    private String           message;
    private boolean          isRead;
    private String           actionUrl;
    private LocalDateTime    createdAt;
    private LocalDateTime    readAt;

    /**
     * Constructs a Notification.
     * @param notificationId database ID (0 for new notifications)
     * @param recipient      the user to be notified
     * @param match          associated match, or null for system notifications
     * @param notifType      type of notification
     * @param title          short notification title
     * @param message        full notification message
     * @param actionUrl      optional deep-link URL (e.g., "/matches/42")
     */
    public Notification(int notificationId, User recipient, Match match,
                        NotificationType notifType, String title, String message,
                        String actionUrl) {
        this.notificationId = notificationId;
        this.recipient      = recipient;
        this.match          = match;
        this.notifType      = notifType;
        this.title          = title;
        this.message        = message;
        this.actionUrl      = actionUrl;
        this.isRead         = false;
        this.createdAt      = LocalDateTime.now();
    }

    /** Marks this notification as read and records the timestamp. */
    public void markAsRead() {
        this.isRead  = true;
        this.readAt  = LocalDateTime.now();
    }

    // ── Identifiable ─────────────────────────────────────────────
    @Override
    public int getId() { return notificationId; }

    // ── Getters & Setters ─────────────────────────────────────────

    public int              getNotificationId()               { return notificationId; }
    public void             setNotificationId(int id)         { this.notificationId = id; }

    public User             getRecipient()                    { return recipient; }
    public Match            getMatch()                        { return match; }
    public NotificationType getNotifType()                    { return notifType; }

    public String           getTitle()                        { return title; }
    public void             setTitle(String t)                { this.title = t; }

    public String           getMessage()                      { return message; }
    public void             setMessage(String m)              { this.message = m; }

    public boolean          isRead()                          { return isRead; }
    public String           getActionUrl()                    { return actionUrl; }

    public LocalDateTime    getCreatedAt()                    { return createdAt; }
    public void             setCreatedAt(LocalDateTime d)     { this.createdAt = d; }

    public LocalDateTime    getReadAt()                       { return readAt; }
}
