package com.lostfound.model.enums;

/** Lifecycle status of a post. */
public enum PostStatus {
    /** Post is visible and being matched. */
    ACTIVE,
    /** A match has been found and confirmed. */
    MATCHED,
    /** Post was manually closed by the owner. */
    CLOSED,
    /** Post has been archived after a long period. */
    ARCHIVED
}
