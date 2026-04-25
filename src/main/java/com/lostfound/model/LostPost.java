package com.lostfound.model;

import com.lostfound.model.enums.PostType;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a post created by a user who has LOST an item.
 * Extends the abstract Post class with reward and search-area fields.
 */
public class LostPost extends Post {

    private BigDecimal rewardAmount;
    private String     timeRange;   // e.g., "Between 2pm–4pm"
    private String     searchArea;  // e.g., "Library block and cafeteria"

    /**
     * Constructs a LostPost. Post type is automatically set to LOST.
     * @param postId       database ID (0 for new posts)
     * @param title        post title
     * @param description  item description (used for keyword extraction)
     * @param user         owner of this post
     * @param itemCategory item category (e.g., Electronics)
     * @param locationName where the item was lost
     * @param dateOccurred date the item was lost
     */
    public LostPost(int postId, String title, String description, User user,
                    String itemCategory, String locationName, LocalDate dateOccurred) {
        super(postId, title, description, user, itemCategory, PostType.LOST, locationName, dateOccurred);
        this.rewardAmount = BigDecimal.ZERO;
    }

    /**
     * Creates a preliminary Match between this LostPost and a candidate FoundPost.
     * The actual similarity score is computed by MatchingAlgorithm in the service layer.
     * @param other the candidate post (must be a FoundPost)
     * @return preliminary Match object, or null if types are incompatible
     */
    @Override
    public Match match(Post other) {
        if (!(other instanceof FoundPost)) return null;
        return new Match(0, this, (FoundPost) other, 0.0, "Pending score calculation");
    }

    // ── Getters & Setters ─────────────────────────────────────────

    public BigDecimal getRewardAmount()              { return rewardAmount; }
    public void       setRewardAmount(BigDecimal r)  { this.rewardAmount = r; }

    public String getTimeRange()                     { return timeRange; }
    public void   setTimeRange(String t)             { this.timeRange = t; }

    public String getSearchArea()                    { return searchArea; }
    public void   setSearchArea(String s)            { this.searchArea = s; }
}
