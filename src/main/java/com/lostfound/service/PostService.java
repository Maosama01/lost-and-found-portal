package com.lostfound.service;

import com.lostfound.exceptions.DuplicatePostException;
import com.lostfound.exceptions.PostNotFoundException;
import com.lostfound.model.Post;
import com.lostfound.model.enums.PostStatus;
import com.lostfound.model.enums.PostType;
import com.lostfound.repository.PostRepository;
import com.lostfound.threading.MatchingEngine;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Business logic for post creation, retrieval, search, and management.
 * Delegates persistence to PostRepository and enqueues new posts in MatchingEngine.
 */
public class PostService {

    private final PostRepository postRepository;
    private final MatchingEngine matchingEngine;

    public PostService(PostRepository postRepository, MatchingEngine matchingEngine) {
        this.postRepository = postRepository;
        this.matchingEngine = matchingEngine;
    }

    /**
     * Creates and persists a new post, then enqueues it for matching.
     * Prevents duplicate posts (same title + user within the last hour).
     * @param post the post to create
     * @throws DuplicatePostException if an identical post was recently created
     */
    public void createPost(Post post) throws DuplicatePostException {
        boolean duplicate = postRepository.findByUser(post.getUser().getUserId()).stream()
                .anyMatch(p -> p.getTitle().equalsIgnoreCase(post.getTitle())
                        && p.getCreatedAt().isAfter(java.time.LocalDateTime.now().minusHours(1)));
        if (duplicate) {
            throw new DuplicatePostException("You already created a similar post in the last hour: " + post.getTitle());
        }
        postRepository.save(post);
        matchingEngine.addToMatchQueue(post);
        System.out.println("[PostService] Post created and enqueued: " + post.getTitle());
    }

    /**
     * Retrieves a post by its ID.
     * @param postId the post ID
     * @return the Post object
     * @throws PostNotFoundException if no post with the given ID exists
     */
    public Post getPostById(int postId) throws PostNotFoundException {
        return postRepository.findById(postId)
                .orElseThrow(() -> new PostNotFoundException("Post not found with ID: " + postId, 2001));
    }

    /**
     * Returns all posts created by a specific user.
     * @param userId the user's ID
     * @return list of the user's posts
     */
    public List<Post> getPostsByUser(int userId) {
        return postRepository.findByUser(userId);
    }

    /**
     * Searches for active posts matching a keyword.
     * Uses in-memory keyword set + title/description string matching.
     * Results are sorted by view count descending.
     * @param keyword the search term
     * @return filtered and sorted list of posts
     */
    public List<Post> searchPosts(String keyword) {
        String kw = keyword.toLowerCase().trim();
        return postRepository.findAll().stream()
                .filter(p -> p.getPostStatus() == PostStatus.ACTIVE)
                .filter(p -> p.getKeywords().contains(kw)
                          || (p.getTitle()       != null && p.getTitle().toLowerCase().contains(kw))
                          || (p.getDescription() != null && p.getDescription().toLowerCase().contains(kw)))
                .sorted((p1, p2) -> Integer.compare(p2.getViewCount(), p1.getViewCount()))
                .collect(Collectors.toList());
    }

    /**
     * Returns active posts filtered by category, using a lambda predicate.
     * @param category the item category string (case-insensitive)
     * @return filtered list
     */
    public List<Post> getPostsByCategory(String category) {
        return postRepository.filterBy(p ->
                p.getPostStatus() == PostStatus.ACTIVE
                && p.getItemCategory() != null
                && p.getItemCategory().equalsIgnoreCase(category));
    }

    /**
     * Returns all active posts sorted by creation date (newest first).
     * @return sorted list of active posts
     */
    public List<Post> getActivePostsSortedByDate() {
        return postRepository.filterBy(p -> p.getPostStatus() == PostStatus.ACTIVE)
                .stream()
                .sorted((p1, p2) -> p2.getCreatedAt().compareTo(p1.getCreatedAt()))
                .collect(Collectors.toList());
    }

    /**
     * Returns active posts of the specified type (LOST or FOUND).
     * @param type the post type to filter by
     * @return filtered list
     */
    public List<Post> getPostsByType(PostType type) {
        return postRepository.filterBy(
                p -> p.getPostType() == type && p.getPostStatus() == PostStatus.ACTIVE);
    }

    /**
     * Returns active posts within a geographic radius using Haversine distance.
     * @param lat      centre latitude
     * @param lng      centre longitude
     * @param radiusKm maximum distance in kilometres
     * @return posts within the radius
     */
    public List<Post> getPostsByLocation(double lat, double lng, double radiusKm) {
        return postRepository.filterBy(p -> {
            if (p.getPostStatus() != PostStatus.ACTIVE) return false;
            double dLat = Math.toRadians(p.getLocationLat() - lat);
            double dLon = Math.toRadians(p.getLocationLng() - lng);
            double a = Math.sin(dLat/2)*Math.sin(dLat/2)
                     + Math.cos(Math.toRadians(lat))*Math.cos(Math.toRadians(p.getLocationLat()))
                     * Math.sin(dLon/2)*Math.sin(dLon/2);
            double km = 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
            return km <= radiusKm;
        });
    }

    /**
     * Closes a post (ACTIVE → CLOSED).
     * @param postId the ID of the post to close
     * @throws PostNotFoundException if no post with the given ID exists
     */
    public void closePost(int postId) throws PostNotFoundException {
        Post post = getPostById(postId);
        post.close();
        postRepository.update(post);
    }

    /**
     * Increments the view count of a post by 1.
     * @param postId the post's ID
     */
    public void incrementViews(int postId) {
        postRepository.findById(postId).ifPresent(p -> {
            p.incrementViews();
            postRepository.update(p);
        });
    }

    /**
     * Updates an existing post record.
     * @param post the post with updated fields
     */
    public void updatePost(Post post) {
        postRepository.update(post);
    }

    /**
     * Returns statistics about all posts using Stream API.
     * @return map with keys: total, active, matched, closed, lost, found
     */
    public Map<String, Long> getPostStatistics() {
        List<Post> all = postRepository.findAll();
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("total",   (long) all.size());
        stats.put("active",  all.stream().filter(p -> p.getPostStatus() == PostStatus.ACTIVE).count());
        stats.put("matched", all.stream().filter(p -> p.getPostStatus() == PostStatus.MATCHED).count());
        stats.put("closed",  all.stream().filter(p -> p.getPostStatus() == PostStatus.CLOSED).count());
        stats.put("lost",    all.stream().filter(p -> p.getPostType()   == PostType.LOST).count());
        stats.put("found",   all.stream().filter(p -> p.getPostType()   == PostType.FOUND).count());
        return stats;
    }
}
