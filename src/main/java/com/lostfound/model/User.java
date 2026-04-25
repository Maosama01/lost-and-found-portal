package com.lostfound.model;

import com.lostfound.interfaces.Identifiable;
import com.lostfound.interfaces.Notifiable;
import com.lostfound.model.enums.UserType;

import java.time.LocalDateTime;

/**
 * Abstract base class for all user types (Student, Admin).
 * Enforces common identity, authentication, and notification contracts.
 */
public abstract class User implements Identifiable, Notifiable {

    private int           userId;
    private String        username;
    private String        passwordHash;
    private String        email;
    private String        fullName;
    private String        phone;
    private UserType      userType;
    private int           reputation;
    private boolean       isActive;
    private String        sessionToken;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Constructs a User with all required fields.
     * Reputation starts at 0, account is active by default.
     */
    public User(int userId, String username, String passwordHash,
                String email, String fullName, UserType userType) {
        this.userId       = userId;
        this.username     = username;
        this.passwordHash = passwordHash;
        this.email        = email;
        this.fullName     = fullName;
        this.userType     = userType;
        this.reputation   = 0;
        this.isActive     = true;
        this.createdAt    = LocalDateTime.now();
        this.updatedAt    = LocalDateTime.now();
    }

    // ── Identifiable ──────────────────────────────────────────────
    @Override
    public int getId() { return userId; }

    // ── Reputation helpers ────────────────────────────────────────

    /** Adds points to this user's reputation (capped at 100). */
    public void addReputation(int points) {
        this.reputation = Math.min(100, this.reputation + points);
    }

    /** Removes points from this user's reputation (floor at 0). */
    public void removeReputation(int points) {
        this.reputation = Math.max(0, this.reputation - points);
    }

    // ── Abstract methods ──────────────────────────────────────────

    /** Returns the dashboard type identifier for this user. */
    public abstract String getDashboard();

    /** Returns a personalized welcome message. */
    public abstract String getWelcomeMessage();

    // ── Notifiable defaults ───────────────────────────────────────

    @Override
    public void onMatchFound(Match match) {
        System.out.println("[NOTIFICATION] New match for " + username
                + " | Score: " + match.getMatchScore() + "%");
    }

    @Override
    public void onMessageReceived(Message message) {
        System.out.println("[NOTIFICATION] New message for " + username
                + " from " + message.getSender().getUsername());
    }

    @Override
    public void onPostActivity(String activity) {
        System.out.println("[NOTIFICATION] Post activity for " + username + ": " + activity);
    }

    // ── Getters & Setters ─────────────────────────────────────────

    public int    getUserId()                 { return userId; }
    public void   setUserId(int id)           { this.userId = id; }

    public String getUsername()               { return username; }
    public void   setUsername(String u)       { this.username = u; }

    public String getPasswordHash()           { return passwordHash; }
    public void   setPasswordHash(String pwd) { this.passwordHash = pwd; }

    public String getEmail()                  { return email; }
    public void   setEmail(String e)          { this.email = e; }

    public String getFullName()               { return fullName; }
    public void   setFullName(String fn)      { this.fullName = fn; }

    public String getPhone()                  { return phone; }
    public void   setPhone(String p)          { this.phone = p; }

    public UserType getUserType()             { return userType; }
    public void     setUserType(UserType t)   { this.userType = t; }

    public int  getReputation()               { return reputation; }
    public void setReputation(int r)          { this.reputation = Math.max(0, Math.min(100, r)); }

    public boolean isActive()                 { return isActive; }
    public void    setActive(boolean a)       { this.isActive = a; }

    public String getSessionToken()           { return sessionToken; }
    public void   setSessionToken(String t)   { this.sessionToken = t; }

    public LocalDateTime getCreatedAt()       { return createdAt; }
    public LocalDateTime getUpdatedAt()       { return updatedAt; }
    public void          setUpdatedAt(LocalDateTime d) { this.updatedAt = d; }

    @Override
    public String toString() {
        return "User{id=" + userId + ", username='" + username + "', type=" + userType + "}";
    }
}
