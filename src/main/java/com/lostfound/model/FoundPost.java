package com.lostfound.model;

import com.lostfound.model.enums.PostType;

import java.time.LocalDate;

/**
 * Represents a post created by a user who has FOUND an item.
 * Extends the abstract Post class with find-date and finder notes.
 */
public class FoundPost extends Post {

    private LocalDate findDate;
    private String    finderNotes;

    /**
     * Constructs a FoundPost. Post type is automatically set to FOUND.
     * @param postId       database ID (0 for new posts)
     * @param title        post title
     * @param description  item description (used for keyword extraction)
     * @param user         owner of this post (the finder)
     * @param itemCategory item category (e.g., Electronics)
     * @param locationName where the item was found
     * @param dateOccurred date the item was found
     */
    public FoundPost(int postId, String title, String description, User user,
                     String itemCategory, String locationName, LocalDate dateOccurred) {
        super(postId, title, description, user, itemCategory, PostType.FOUND, locationName, dateOccurred);
        this.findDate = dateOccurred;
    }

    /**
     * Creates a preliminary Match between this FoundPost and a candidate LostPost.
     * @param other the candidate post (must be a LostPost)
     * @return preliminary Match object, or null if types are incompatible
     */
    @Override
    public Match match(Post other) {
        if (!(other instanceof LostPost)) return null;
        return new Match(0, (LostPost) other, this, 0.0, "Pending score calculation");
    }

    // ── Getters & Setters ─────────────────────────────────────────

    public LocalDate getFindDate()              { return findDate; }
    public void      setFindDate(LocalDate d)   { this.findDate = d; }

    public String getFinderNotes()              { return finderNotes; }
    public void   setFinderNotes(String fn)     { this.finderNotes = fn; }
}
