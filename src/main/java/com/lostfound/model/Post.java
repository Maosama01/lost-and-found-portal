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
 * Subclasses must implement the {@code match(Post)} method with their specific logic.
 */
public abstract class Post implements Identifiable, Searchable<Post> {

    /** Common stopwords to strip during keyword extraction. */
    private static final Set<String> STOPWORDS = new HashSet<>(Arrays.asList(
            "the", "a", "an", "is", "it", "in", "on", "at", "my", "i",
            "was", "and", "or", "of", "to", "for", "with", "this", "that",
            "near", "have", "has", "had", "been", "from", "by"
    ));

    protected int           postId;
    protected User          user;
    protected PostType      postType;
    protected String        title;
    protected String        description;
    protected String        itemCategory;
    protected String        itemColor;
    protected String        itemBrand;
    protected String        locationName;
    protected double        locationLat;
    protected double        locationLng;
    protected LocalDate     dateOccurred;
    protected Set<String>   keywords;
    protected String        imagePath;
    protected PostStatus    postStatus;
    protected int           viewCount;
    protected LocalDateTime createdAt;
    protected LocalDateTime updatedAt;

    /**
     * Constructs a Post with all required fields.
     * Keywords are automatically extracted from the description.
     */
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
    @Override
    public int getId() { return postId; }

    /**
     * Extracts unique keywords from the post description.
     * Removes stopwords and tokens shorter than 3 characters.
     * @return deduplicated Set of keyword strings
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
        // Also add title tokens
        if (title != null) {
            for (String token : title.toLowerCase().split("\\s+")) {
                String clean = token.replaceAll("[^a-z0-9]", "");
                if (clean.length() >= 3 && !STOPWORDS.contains(clean)) {
                    kws.add(clean);
                }
            }
        }
        return kws;
    }

    /** Transitions this post to CLOSED status. */
    public void close()       { this.postStatus = PostStatus.CLOSED;   this.updatedAt = LocalDateTime.now(); }

    /** Transitions this post to ARCHIVED status. */
    public void archive()     { this.postStatus = PostStatus.ARCHIVED; this.updatedAt = LocalDateTime.now(); }

    /** Transitions this post to MATCHED status. */
    public void markMatched() { this.postStatus = PostStatus.MATCHED;  this.updatedAt = LocalDateTime.now(); }

    /** Increments the view counter by 1. */
    public void incrementViews() { this.viewCount++; }

    /**
     * Attempts to create a Match between this post and another post.
     * LostPost matches with FoundPost and vice versa.
     * The actual scoring is performed by MatchingAlgorithm in the service layer.
     * @param other the candidate post to match against
     * @return a Match object (with score 0 pending algorithm evaluation), or null if types are incompatible
     */
    public abstract Match match(Post other);

    // ── Searchable stubs (implemented in PostService/PostRepository) ──

    @Override
    public List<Post> search(String keyword) { throw new UnsupportedOperationException("Use PostService.searchPosts()"); }

    @Override
    public List<Post> filterByCategory(String category) { throw new UnsupportedOperationException("Use PostService.getPostsByCategory()"); }

    @Override
    public List<Post> sortBy(Comparator<Post> comparator) { throw new UnsupportedOperationException("Use PostService.getActivePostsSortedByDate()"); }

    // ── Getters & Setters ─────────────────────────────────────────

    public int          getPostId()                     { return postId; }
    public void         setPostId(int id)               { this.postId = id; }

    public User         getUser()                       { return user; }
    public void         setUser(User u)                 { this.user = u; }

    public PostType     getPostType()                   { return postType; }

    public String       getTitle()                      { return title; }
    public void         setTitle(String t)              { this.title = t; }

    public String       getDescription()                { return description; }
    public void         setDescription(String d)        { this.description = d; this.keywords = extractKeywords(); }

    public String       getItemCategory()               { return itemCategory; }
    public void         setItemCategory(String c)       { this.itemCategory = c; }

    public String       getItemColor()                  { return itemColor; }
    public void         setItemColor(String c)          { this.itemColor = c; }

    public String       getItemBrand()                  { return itemBrand; }
    public void         setItemBrand(String b)          { this.itemBrand = b; }

    public String       getLocationName()               { return locationName; }
    public void         setLocationName(String l)       { this.locationName = l; }

    public double       getLocationLat()                { return locationLat; }
    public void         setLocationLat(double lat)      { this.locationLat = lat; }

    public double       getLocationLng()                { return locationLng; }
    public void         setLocationLng(double lng)      { this.locationLng = lng; }

    public LocalDate    getDateOccurred()               { return dateOccurred; }
    public void         setDateOccurred(LocalDate d)    { this.dateOccurred = d; }

    public Set<String>  getKeywords()                   { return keywords; }
    public void         setKeywords(Set<String> kw)     { this.keywords = kw; }

    public String       getImagePath()                  { return imagePath; }
    public void         setImagePath(String p)          { this.imagePath = p; }

    public PostStatus   getPostStatus()                 { return postStatus; }
    public void         setPostStatus(PostStatus s)     { this.postStatus = s; }

    public int          getViewCount()                  { return viewCount; }
    public void         setViewCount(int v)             { this.viewCount = v; }

    public LocalDateTime getCreatedAt()                 { return createdAt; }
    public void          setCreatedAt(LocalDateTime d)  { this.createdAt = d; }

    public LocalDateTime getUpdatedAt()                 { return updatedAt; }
    public void          setUpdatedAt(LocalDateTime d)  { this.updatedAt = d; }

    @Override
    public String toString() {
        return "Post{id=" + postId + ", type=" + postType
                + ", title='" + title + "', status=" + postStatus + "}";
    }
}
