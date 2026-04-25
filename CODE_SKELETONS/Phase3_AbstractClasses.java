package com.lostfound.model.enums;
public enum UserType     { STUDENT, ADMIN }
package com.lostfound.model.enums;
public enum PostType     { LOST, FOUND }
package com.lostfound.model.enums;
public enum PostStatus   { ACTIVE, MATCHED, CLOSED, ARCHIVED }
package com.lostfound.model.enums;
public enum MatchStatus  { SUGGESTED, CONFIRMED, REJECTED, RESOLVED }
package com.lostfound.model.enums;
public enum NotificationType { NEW_MATCH, MESSAGE, POST_ACTIVITY, SYSTEM }

// ═══════════════════════════════════════════════════════════════════
// USER.java  (abstract)
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.model;

import com.lostfound.interfaces.Identifiable;
import com.lostfound.interfaces.Notifiable;
import com.lostfound.model.enums.UserType;
import java.time.LocalDateTime;

/**
 * Abstract base class for all user types in the system.
 * Implements Identifiable and Notifiable interfaces.
 */
public abstract class User implements Identifiable, Notifiable {

    private int userId;
    private String username;
    private String passwordHash;
    private String email;
    private String fullName;
    private String phone;
    private UserType userType;
    private int reputation;
    private boolean isActive;
    private String sessionToken;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Full constructor for User.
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

    // ── Getters & Setters ─────────────────────────────────────────
    public int    getUserId()       { return userId; }
    public void   setUserId(int id) { this.userId = id; }

    public String getUsername()          { return username; }
    public void   setUsername(String u)  { this.username = u; }

    public String getPasswordHash()           { return passwordHash; }
    public void   setPasswordHash(String pwd) { this.passwordHash = pwd; }

    public String getEmail()           { return email; }
    public void   setEmail(String e)   { this.email = e; }

    public String getFullName()          { return fullName; }
    public void   setFullName(String fn) { this.fullName = fn; }

    public String getPhone()           { return phone; }
    public void   setPhone(String p)   { this.phone = p; }

    public UserType getUserType()          { return userType; }
    public void     setUserType(UserType t){ this.userType = t; }

    public int  getReputation()       { return reputation; }
    public void setReputation(int r)  { this.reputation = Math.max(0, Math.min(100, r)); }

    public boolean isActive()            { return isActive; }
    public void    setActive(boolean a)  { this.isActive = a; }

    public String getSessionToken()          { return sessionToken; }
    public void   setSessionToken(String t)  { this.sessionToken = t; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    // ── Reputation helpers ────────────────────────────────────────
    /** Adds points to reputation (capped at 100). */
    public void addReputation(int points) {
        this.reputation = Math.min(100, this.reputation + points);
    }

    /** Removes points from reputation (floor at 0). */
    public void removeReputation(int points) {
        this.reputation = Math.max(0, this.reputation - points);
    }

    // ── Abstract methods ──────────────────────────────────────────
    /** Returns the type of dashboard this user should see. */
    public abstract String getDashboard();

    /** Returns a personalized welcome message. */
    public abstract String getWelcomeMessage();

    // ── Notifiable defaults ───────────────────────────────────────
    @Override
    public void onMatchFound(Match match) {
        System.out.println("[NOTIFICATION] Match found for user " + username
                + " | Score: " + match.getMatchScore());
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

    @Override
    public String toString() {
        return "User{id=" + userId + ", username='" + username + "', type=" + userType + "}";
    }
}

// ═══════════════════════════════════════════════════════════════════
// STUDENT.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.model;

import com.lostfound.model.enums.UserType;
import java.util.ArrayList;
import java.util.List;

/** Represents a student user. Extends User. */
public class Student extends User {

    private String enrollmentNo;
    private String department;
    private int    semester;
    private List<Post> favorites;

    public Student(int userId, String username, String passwordHash,
                   String email, String fullName,
                   String enrollmentNo, String department, int semester) {
        super(userId, username, passwordHash, email, fullName, UserType.STUDENT);
        this.enrollmentNo = enrollmentNo;
        this.department   = department;
        this.semester     = semester;
        this.favorites    = new ArrayList<>();
    }

    public String getEnrollmentNo()          { return enrollmentNo; }
    public void   setEnrollmentNo(String e)  { this.enrollmentNo = e; }

    public String getDepartment()          { return department; }
    public void   setDepartment(String d)  { this.department = d; }

    public int  getSemester()       { return semester; }
    public void setSemester(int s)  { this.semester = s; }

    public List<Post> getFavorites() { return favorites; }

    /** Adds a post to this student's favorites list. */
    public void addFavorite(Post post) {
        if (!favorites.contains(post)) favorites.add(post);
    }

    /** Removes a post from this student's favorites list. */
    public void removeFavorite(Post post) {
        favorites.remove(post);
    }

    @Override public String getDashboard()     { return "STUDENT_DASHBOARD"; }
    @Override public String getWelcomeMessage(){ return "Welcome, " + getFullName() + "!"; }
}

// ═══════════════════════════════════════════════════════════════════
// ADMIN.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.model;

import com.lostfound.model.enums.UserType;

/** Represents an admin user. Extends User. */
public class Admin extends User {

    private String adminCode;

    public Admin(int userId, String username, String passwordHash,
                 String email, String fullName, String adminCode) {
        super(userId, username, passwordHash, email, fullName, UserType.ADMIN);
        this.adminCode = adminCode;
    }

    public String getAdminCode()          { return adminCode; }
    public void   setAdminCode(String c)  { this.adminCode = c; }

    @Override public String getDashboard()     { return "ADMIN_DASHBOARD"; }
    @Override public String getWelcomeMessage(){ return "Admin Panel — Welcome, " + getFullName(); }
}

// ═══════════════════════════════════════════════════════════════════
// POST.java  (abstract)
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.model;

import com.lostfound.interfaces.Identifiable;
import com.lostfound.interfaces.Searchable;
import com.lostfound.model.enums.PostStatus;
import com.lostfound.model.enums.PostType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Abstract base class for LOST and FOUND posts.
 */
public abstract class Post implements Identifiable, Searchable<Post> {

    private static final Set<String> STOPWORDS = new HashSet<>(Arrays.asList(
            "the", "a", "an", "is", "it", "in", "on", "at", "my", "i",
            "was", "and", "or", "of", "to", "for", "with", "this", "that"
    ));

    protected int          postId;
    protected User         user;
    protected PostType     postType;
    protected String       title;
    protected String       description;
    protected String       itemCategory;
    protected String       itemColor;
    protected String       itemBrand;
    protected String       locationName;
    protected double       locationLat;
    protected double       locationLng;
    protected LocalDate    dateOccurred;
    protected Set<String>  keywords;
    protected String       imagePath;
    protected PostStatus   postStatus;
    protected int          viewCount;
    protected LocalDateTime createdAt;
    protected LocalDateTime updatedAt;

    public Post(int postId, String title, String description, User user,
                String itemCategory, PostType postType,
                String locationName, LocalDate dateOccurred) {
        this.postId       = postId;
        this.title        = title;
        this.description  = description;
        this.user         = user;
        this.itemCategory = itemCategory;
        this.postType     = postType;
        this.locationName = locationName;
        this.dateOccurred = dateOccurred;
        this.postStatus   = PostStatus.ACTIVE;
        this.viewCount    = 0;
        this.createdAt    = LocalDateTime.now();
        this.updatedAt    = LocalDateTime.now();
        this.keywords     = extractKeywords();
    }

    // ── Identifiable ──────────────────────────────────────────────
    @Override public int getId() { return postId; }

    /**
     * Extracts unique keywords from the post description.
     * Removes stopwords and short tokens.
     * @return Set of unique keyword strings
     */
    public Set<String> extractKeywords() {
        Set<String> kws = new HashSet<>();
        if (description == null || description.isBlank()) return kws;
        for (String token : description.toLowerCase().split("\\s+")) {
            String clean = token.replaceAll("[^a-z0-9]", "");
            if (clean.length() >= 3 && !STOPWORDS.contains(clean)) {
                kws.add(clean);
            }
        }
        return kws;
    }

    /** Closes this post (ACTIVE → CLOSED). */
    public void close()       { this.postStatus = PostStatus.CLOSED; }

    /** Archives this post (any → ARCHIVED). */
    public void archive()     { this.postStatus = PostStatus.ARCHIVED; }

    /** Marks this post as matched (ACTIVE → MATCHED). */
    public void markMatched() { this.postStatus = PostStatus.MATCHED; }

    /** Increments the view counter by 1. */
    public void incrementViews() { this.viewCount++; }

    /**
     * Attempts to create a Match between this post and another post.
     * Implemented differently by LostPost and FoundPost.
     * @param other the other post
     * @return Match object or null if no match
     */
    public abstract Match match(Post other);

    // ── Getters & Setters ─────────────────────────────────────────
    public int          getPostId()                    { return postId; }
    public void         setPostId(int id)              { this.postId = id; }
    public User         getUser()                      { return user; }
    public PostType     getPostType()                  { return postType; }
    public String       getTitle()                     { return title; }
    public void         setTitle(String t)             { this.title = t; }
    public String       getDescription()               { return description; }
    public void         setDescription(String d)       { this.description = d; this.keywords = extractKeywords(); }
    public String       getItemCategory()              { return itemCategory; }
    public void         setItemCategory(String c)      { this.itemCategory = c; }
    public String       getItemColor()                 { return itemColor; }
    public void         setItemColor(String c)         { this.itemColor = c; }
    public String       getItemBrand()                 { return itemBrand; }
    public void         setItemBrand(String b)         { this.itemBrand = b; }
    public String       getLocationName()              { return locationName; }
    public void         setLocationName(String l)      { this.locationName = l; }
    public double       getLocationLat()               { return locationLat; }
    public void         setLocationLat(double lat)     { this.locationLat = lat; }
    public double       getLocationLng()               { return locationLng; }
    public void         setLocationLng(double lng)     { this.locationLng = lng; }
    public LocalDate    getDateOccurred()              { return dateOccurred; }
    public void         setDateOccurred(LocalDate d)   { this.dateOccurred = d; }
    public Set<String>  getKeywords()                  { return keywords; }
    public void         setKeywords(Set<String> kw)    { this.keywords = kw; }
    public String       getImagePath()                 { return imagePath; }
    public void         setImagePath(String p)         { this.imagePath = p; }
    public PostStatus   getPostStatus()                { return postStatus; }
    public void         setPostStatus(PostStatus s)    { this.postStatus = s; }
    public int          getViewCount()                 { return viewCount; }
    public LocalDateTime getCreatedAt()                { return createdAt; }
    public LocalDateTime getUpdatedAt()                { return updatedAt; }

    @Override
    public String toString() {
        return "Post{id=" + postId + ", type=" + postType
                + ", title='" + title + "', status=" + postStatus + "}";
    }
}

// ═══════════════════════════════════════════════════════════════════
// LOSTPOST.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.model;

import com.lostfound.model.enums.PostType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** A post created when someone has LOST an item. */
public class LostPost extends Post {

    private BigDecimal rewardAmount;
    private String     timeRange;
    private String     searchArea;

    public LostPost(int postId, String title, String description, User user,
                    String itemCategory, String locationName, LocalDate dateOccurred) {
        super(postId, title, description, user, itemCategory, PostType.LOST, locationName, dateOccurred);
        this.rewardAmount = BigDecimal.ZERO;
    }

    @Override
    public Match match(Post other) {
        // Polymorphic: LostPost can only match with a FoundPost
        if (!(other instanceof FoundPost)) return null;
        // The actual scoring is delegated to MatchingAlgorithm via MatchService
        return new Match(0, this, (FoundPost) other, 0.0, "Pending score calculation");
    }

    // Searchable<Post> stubs — implementation in PostService/PostRepository
    @Override public List<Post> search(String keyword)       { throw new UnsupportedOperationException(); }
    @Override public List<Post> filterByCategory(String cat) { throw new UnsupportedOperationException(); }
    @Override public List<Post> sortBy(java.util.Comparator<Post> c) { throw new UnsupportedOperationException(); }

    public BigDecimal getRewardAmount()              { return rewardAmount; }
    public void       setRewardAmount(BigDecimal r)  { this.rewardAmount = r; }
    public String     getTimeRange()                 { return timeRange; }
    public void       setTimeRange(String t)         { this.timeRange = t; }
    public String     getSearchArea()                { return searchArea; }
    public void       setSearchArea(String s)        { this.searchArea = s; }
}

// ═══════════════════════════════════════════════════════════════════
// FOUNDPOST.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.model;

import com.lostfound.model.enums.PostType;
import java.time.LocalDate;
import java.util.List;

/** A post created when someone has FOUND an item. */
public class FoundPost extends Post {

    private LocalDate findDate;
    private String    finderNotes;

    public FoundPost(int postId, String title, String description, User user,
                     String itemCategory, String locationName, LocalDate dateOccurred) {
        super(postId, title, description, user, itemCategory, PostType.FOUND, locationName, dateOccurred);
        this.findDate = dateOccurred;
    }

    @Override
    public Match match(Post other) {
        if (!(other instanceof LostPost)) return null;
        return new Match(0, (LostPost) other, this, 0.0, "Pending score calculation");
    }

    @Override public List<Post> search(String keyword)       { throw new UnsupportedOperationException(); }
    @Override public List<Post> filterByCategory(String cat) { throw new UnsupportedOperationException(); }
    @Override public List<Post> sortBy(java.util.Comparator<Post> c) { throw new UnsupportedOperationException(); }

    public LocalDate getFindeDate()             { return findDate; }
    public void      setFindDate(LocalDate d)   { this.findDate = d; }
    public String    getFinderNotes()           { return finderNotes; }
    public void      setFinderNotes(String fn)  { this.finderNotes = fn; }
}
