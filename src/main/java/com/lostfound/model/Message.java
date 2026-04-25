package com.lostfound.model;

import com.lostfound.interfaces.Identifiable;

import java.time.LocalDateTime;

/**
 * Represents a direct message exchanged between two matched users.
 */
public class Message implements Identifiable {

    private int           messageId;
    private Match         match;
    private User          sender;
    private User          receiver;
    private String        content;
    private boolean       isRead;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;

    /**
     * Constructs a Message.
     * @param messageId database ID (0 for new messages)
     * @param match     the match this conversation belongs to
     * @param sender    the user sending the message
     * @param receiver  the user receiving the message
     * @param content   message text
     */
    public Message(int messageId, Match match, User sender, User receiver, String content) {
        this.messageId = messageId;
        this.match     = match;
        this.sender    = sender;
        this.receiver  = receiver;
        this.content   = content;
        this.isRead    = false;
        this.createdAt = LocalDateTime.now();
    }

    /** Marks this message as read and records the timestamp. */
    public void markAsRead() {
        this.isRead = true;
        this.readAt = LocalDateTime.now();
    }

    // ── Identifiable ─────────────────────────────────────────────
    @Override
    public int getId() { return messageId; }

    // ── Getters & Setters ─────────────────────────────────────────

    public int           getMessageId()                   { return messageId; }
    public void          setMessageId(int id)             { this.messageId = id; }

    public Match         getMatch()                       { return match; }
    public User          getSender()                      { return sender; }
    public User          getReceiver()                    { return receiver; }

    public String        getContent()                     { return content; }
    public void          setContent(String c)             { this.content = c; }

    public boolean       isRead()                         { return isRead; }

    public LocalDateTime getCreatedAt()                   { return createdAt; }
    public void          setCreatedAt(LocalDateTime d)    { this.createdAt = d; }

    public LocalDateTime getReadAt()                      { return readAt; }
}
