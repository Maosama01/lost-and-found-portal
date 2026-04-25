// ═══════════════════════════════════════════════════════════════════
// AUTHSERVICE.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.service;

import com.lostfound.exceptions.DuplicateUserException;
import com.lostfound.exceptions.InvalidLoginException;
import com.lostfound.exceptions.UserNotFoundException;
import com.lostfound.model.User;
import com.lostfound.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Handles authentication, registration, and session management.
 */
public class AuthService {

    private final UserRepository userRepository;
    private final Set<String>    activeSessions;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.activeSessions = new HashSet<>();
    }

    /**
     * Authenticates a user and creates a session token.
     * @param username plaintext username
     * @param password plaintext password
     * @return authenticated User
     * @throws InvalidLoginException if credentials are invalid
     */
    public User login(String username, String password) throws InvalidLoginException {
        Optional<User> optUser = userRepository.findByUsername(username);
        if (optUser.isEmpty()) {
            throw new InvalidLoginException("User not found: " + username, 2004);
        }
        User user = optUser.get();
        if (!user.isActive()) {
            throw new InvalidLoginException("Account is deactivated: " + username, 2004);
        }
        String hash = hashPassword(password);
        if (!hash.equals(user.getPasswordHash())) {
            throw new InvalidLoginException("Invalid password for user: " + username, 2004);
        }
        String token = UUID.randomUUID().toString();
        user.setSessionToken(token);
        activeSessions.add(token);
        userRepository.update(user);
        return user;
    }

    /**
     * Registers a new user in the system.
     * @param user the user to register (password must be pre-set as plaintext)
     * @throws DuplicateUserException if username or email already exists
     */
    public void register(User user) throws DuplicateUserException {
        Optional<User> existing = userRepository.findByUsername(user.getUsername());
        if (existing.isPresent()) {
            throw new DuplicateUserException("Username already taken: " + user.getUsername());
        }
        user.setPasswordHash(hashPassword(user.getPasswordHash()));
        userRepository.save(user);
    }

    /**
     * Logs out a user by invalidating their session token.
     * @param userId the user's ID
     */
    public void logout(int userId) {
        userRepository.findById(userId).ifPresent(user -> {
            activeSessions.remove(user.getSessionToken());
            user.setSessionToken(null);
            userRepository.update(user);
        });
    }

    /**
     * Verifies a session token and returns the associated user.
     * @param token session token to verify
     * @return User if token is valid, null otherwise
     */
    public User verifySession(String token) {
        if (token == null || !activeSessions.contains(token)) return null;
        return userRepository.findAll().stream()
                .filter(u -> token.equals(u.getSessionToken()))
                .findFirst().orElse(null);
    }

    /**
     * Hashes a plaintext password using SHA-256.
     * @param password plaintext password
     * @return hex-encoded SHA-256 hash
     */
    public String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
// POSTSERVICE.java
// ═══════════════════════════════════════════════════════════════════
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
 * Business logic for post creation, search, and management.
 */
public class PostService {

    private final PostRepository postRepository;
    private final MatchingEngine matchingEngine;

    public PostService(PostRepository postRepository, MatchingEngine matchingEngine) {
        this.postRepository = postRepository;
        this.matchingEngine = matchingEngine;
    }

    /**
     * Creates and saves a new post, then enqueues it for matching.
     * @param post the post to create
     * @throws DuplicatePostException if an identical post exists (same title+user in last hour)
     */
    public void createPost(Post post) throws DuplicatePostException {
        // Check for duplicate: same user, same title in the last 60 minutes
        boolean duplicate = postRepository.findByUser(post.getUser().getUserId()).stream()
                .anyMatch(p -> p.getTitle().equalsIgnoreCase(post.getTitle())
                        && p.getCreatedAt().isAfter(java.time.LocalDateTime.now().minusHours(1)));
        if (duplicate) throw new DuplicatePostException("Duplicate post: " + post.getTitle());

        postRepository.save(post);
        matchingEngine.addToMatchQueue(post);
    }

    /**
     * Retrieves a post by ID.
     * @param postId the post ID
     * @return the Post
     * @throws PostNotFoundException if not found
     */
    public Post getPostById(int postId) throws PostNotFoundException {
        return postRepository.findById(postId)
                .orElseThrow(() -> new PostNotFoundException("Post not found: " + postId, 2001));
    }

    /**
     * Returns all posts created by a specific user.
     */
    public List<Post> getPostsByUser(int userId) {
        return postRepository.findByUser(userId);
    }

    /**
     * Full-text keyword search across post keywords and descriptions.
     * Filtered to ACTIVE posts only, sorted by view count descending.
     */
    public List<Post> searchPosts(String keyword) {
        String kw = keyword.toLowerCase().trim();
        return postRepository.findAll().stream()
                .filter(p -> p.getPostStatus() == PostStatus.ACTIVE)
                .filter(p -> p.getKeywords().contains(kw)
                          || p.getDescription().toLowerCase().contains(kw)
                          || p.getTitle().toLowerCase().contains(kw))
                .sorted((p1, p2) -> Integer.compare(p2.getViewCount(), p1.getViewCount()))
                .collect(Collectors.toList());
    }

    /**
     * Returns active posts filtered by category. Uses lambda predicate.
     */
    public List<Post> getPostsByCategory(String category) {
        return postRepository.filterBy(p ->
                p.getPostStatus() == PostStatus.ACTIVE
                && p.getItemCategory().equalsIgnoreCase(category));
    }

    /**
     * Returns active posts sorted by creation date descending.
     */
    public List<Post> getActivePostsSortedByDate() {
        return postRepository.filterBy(p -> p.getPostStatus() == PostStatus.ACTIVE)
                .stream()
                .sorted((p1, p2) -> p2.getCreatedAt().compareTo(p1.getCreatedAt()))
                .collect(Collectors.toList());
    }

    /**
     * Returns posts of the specified type (LOST or FOUND), ACTIVE only.
     */
    public List<Post> getPostsByType(PostType type) {
        return postRepository.filterBy(p ->
                p.getPostType() == type && p.getPostStatus() == PostStatus.ACTIVE);
    }

    /**
     * Returns posts within a geographic radius using haversine distance.
     */
    public List<Post> getPostsByLocation(double lat, double lng, double radiusKm) {
        return postRepository.filterBy(p ->
                p.getPostStatus() == PostStatus.ACTIVE
                && haversineKm(lat, lng, p.getLocationLat(), p.getLocationLng()) <= radiusKm);
    }

    /** Closes a post (status → CLOSED). */
    public void closePost(int postId) throws PostNotFoundException {
        Post post = getPostById(postId);
        post.close();
        postRepository.update(post);
    }

    /** Increments the view count of a post. */
    public void incrementViews(int postId) {
        postRepository.findById(postId).ifPresent(p -> {
            p.incrementViews();
            postRepository.update(p);
        });
    }

    /** Updates an existing post. */
    public void updatePost(Post post) { postRepository.update(post); }

    /**
     * Returns statistics about posts using stream operations.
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

    private double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat/2)*Math.sin(dLat/2)
                 + Math.cos(Math.toRadians(lat1))*Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon/2)*Math.sin(dLon/2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}

// ═══════════════════════════════════════════════════════════════════
// MATCHSERVICE.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.service;

import com.lostfound.exceptions.InvalidMatchException;
import com.lostfound.exceptions.PostNotFoundException;
import com.lostfound.model.Match;
import com.lostfound.model.Notification;
import com.lostfound.model.User;
import com.lostfound.model.enums.MatchStatus;
import com.lostfound.model.enums.NotificationType;
import com.lostfound.repository.MatchRepository;
import com.lostfound.repository.PostRepository;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;

/**
 * Business logic for match lifecycle: confirm, reject, resolve, export.
 */
public class MatchService {

    private final MatchRepository        matchRepository;
    private final PostRepository         postRepository;
    private final NotificationService    notificationService;

    public MatchService(MatchRepository matchRepository,
                        PostRepository postRepository,
                        NotificationService notificationService) {
        this.matchRepository     = matchRepository;
        this.postRepository      = postRepository;
        this.notificationService = notificationService;
    }

    /**
     * Returns all non-rejected matches for a specific post, sorted by score desc.
     */
    public List<Match> getMatchesForPost(int postId) throws PostNotFoundException {
        postRepository.findById(postId)
                .orElseThrow(() -> new PostNotFoundException("Post not found: " + postId, 2001));
        return matchRepository.findByPost(postId).stream()
                .filter(m -> m.getMatchStatus() != MatchStatus.REJECTED)
                .sorted((m1, m2) -> Double.compare(m2.getMatchScore(), m1.getMatchScore()))
                .collect(Collectors.toList());
    }

    /**
     * Returns all matches where the given user is a party (either side).
     */
    public List<Match> getMatchesForUser(int userId) {
        return matchRepository.findAll().stream()
                .filter(m -> m.getLostPost().getUser().getUserId()  == userId
                          || m.getFoundPost().getUser().getUserId() == userId)
                .collect(Collectors.toList());
    }

    /**
     * Confirms a match on behalf of a user.
     * If both parties confirm, match becomes CONFIRMED and reputation is awarded.
     */
    public void confirmMatch(int matchId, int userId) throws InvalidMatchException {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new InvalidMatchException("Match not found: " + matchId, 2002));

        int user1 = match.getLostPost().getUser().getUserId();
        int user2 = match.getFoundPost().getUser().getUserId();
        if (userId != user1 && userId != user2) {
            throw new InvalidMatchException("User " + userId + " is not a party to match " + matchId, 2002);
        }

        if (userId == user1) match.setConfirmedByUser1(true);
        else                 match.setConfirmedByUser2(true);

        if (match.areBothConfirmed()) {
            match.setMatchStatus(MatchStatus.CONFIRMED);
            match.getLostPost().getUser().addReputation(5);
            match.getFoundPost().getUser().addReputation(5);
            notificationService.createNotification(buildNotification(
                    match.getLostPost().getUser(), match, "Match Confirmed!",
                    "Your match for '" + match.getLostPost().getTitle() + "' is confirmed."));
            notificationService.createNotification(buildNotification(
                    match.getFoundPost().getUser(), match, "Match Confirmed!",
                    "Your match for '" + match.getFoundPost().getTitle() + "' is confirmed."));
        }
        matchRepository.update(match);
    }

    /**
     * Rejects a match suggestion on behalf of a user.
     */
    public void rejectMatch(int matchId, int userId) throws InvalidMatchException {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new InvalidMatchException("Match not found: " + matchId, 2002));
        match.setMatchStatus(MatchStatus.REJECTED);
        matchRepository.update(match);
    }

    /**
     * Resolves a confirmed match — marks posts as MATCHED, awards +10 reputation.
     */
    public void resolveMatch(int matchId) throws InvalidMatchException {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new InvalidMatchException("Match not found: " + matchId, 2002));
        match.markResolved();
        match.getLostPost().markMatched();
        match.getFoundPost().markMatched();
        match.getLostPost().getUser().addReputation(10);
        match.getFoundPost().getUser().addReputation(10);
        postRepository.update(match.getLostPost());
        postRepository.update(match.getFoundPost());
        matchRepository.update(match);
        notificationService.createNotification(buildNotification(
                match.getLostPost().getUser(), match, "Item Recovered! 🎉",
                "Your item '" + match.getLostPost().getTitle() + "' has been recovered!"));
        notificationService.createNotification(buildNotification(
                match.getFoundPost().getUser(), match, "Item Returned! 🎉",
                "The found item has been successfully returned to its owner."));
    }

    /**
     * Exports all matches for a user to CSV or PDF.
     */
    public void exportMatches(int userId, String format, String path) throws IOException {
        List<Match> matches = getMatchesForUser(userId);
        if (matches.isEmpty()) return;
        Match first = matches.get(0); // exportToCSV/PDF iterates internally per match
        if ("CSV".equalsIgnoreCase(format)) first.exportToCSV(path);
        else                                first.exportToPDF(path);
    }

    /**
     * Returns match statistics for a user using stream operations.
     */
    public Map<String, Long> getMatchStatistics(int userId) {
        List<Match> matches = getMatchesForUser(userId);
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("total",     (long) matches.size());
        stats.put("suggested", matches.stream().filter(m -> m.getMatchStatus() == MatchStatus.SUGGESTED).count());
        stats.put("confirmed", matches.stream().filter(m -> m.getMatchStatus() == MatchStatus.CONFIRMED).count());
        stats.put("resolved",  matches.stream().filter(m -> m.getMatchStatus() == MatchStatus.RESOLVED).count());
        stats.put("rejected",  matches.stream().filter(m -> m.getMatchStatus() == MatchStatus.REJECTED).count());
        return stats;
    }

    private Notification buildNotification(User recipient, Match match,
                                           String title, String message) {
        return new Notification(0, recipient, match,
                NotificationType.NEW_MATCH, title, message,
                "/matches/" + match.getMatchId());
    }
}

// ═══════════════════════════════════════════════════════════════════
// NOTIFICATIONSERVICE.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.service;

import com.lostfound.interfaces.Notifiable;
import com.lostfound.model.Message;
import com.lostfound.model.Notification;
import com.lostfound.repository.MessageRepository;
import com.lostfound.repository.NotificationRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Manages in-app notifications and user messages.
 */
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final MessageRepository      messageRepository;
    private final List<Notifiable>       listeners;

    public NotificationService(NotificationRepository notificationRepository,
                               MessageRepository messageRepository) {
        this.notificationRepository = notificationRepository;
        this.messageRepository      = messageRepository;
        this.listeners              = new ArrayList<>();
    }

    /** Saves a notification and notifies all Notifiable listeners. */
    public void createNotification(Notification notif) {
        notificationRepository.save(notif);
        listeners.forEach(l -> l.onPostActivity(notif.getTitle()));
    }

    /** Returns all unread notifications for a user, newest first. */
    public List<Notification> getUnreadNotifications(int userId) {
        return notificationRepository.findByUser(userId).stream()
                .filter(n -> !n.isRead())
                .sorted(Comparator.comparing(Notification::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    /** Returns the count of unread notifications for a user. */
    public int getUnreadCount(int userId) {
        return (int) notificationRepository.findByUser(userId).stream()
                .filter(n -> !n.isRead()).count();
    }

    /** Marks a single notification as read. */
    public void markAsRead(int notificationId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            n.markAsRead();
            notificationRepository.update(n);
        });
    }

    /** Marks all notifications for a user as read. */
    public void markAllAsRead(int userId) {
        notificationRepository.findByUser(userId).stream()
                .filter(n -> !n.isRead())
                .forEach(n -> {
                    n.markAsRead();
                    notificationRepository.update(n);
                });
    }

    /** Saves a message and notifies Notifiable listeners. */
    public void sendMessage(Message message) {
        messageRepository.save(message);
        listeners.forEach(l -> l.onMessageReceived(message));
    }

    /** Returns all messages in a match conversation, oldest first. */
    public List<Message> getConversation(int matchId) {
        return messageRepository.findByMatch(matchId).stream()
                .sorted(Comparator.comparing(Message::getCreatedAt))
                .collect(Collectors.toList());
    }

    /** Marks all messages in a conversation as read for the given user. */
    public void markConversationAsRead(int matchId, int userId) {
        messageRepository.findByMatch(matchId).stream()
                .filter(m -> m.getReceiver().getUserId() == userId && !m.isRead())
                .forEach(m -> {
                    m.markAsRead();
                    messageRepository.update(m);
                });
    }

    public void addNotifiableListener(Notifiable l)    { listeners.add(l); }
    public void removeNotifiableListener(Notifiable l) { listeners.remove(l); }
}
