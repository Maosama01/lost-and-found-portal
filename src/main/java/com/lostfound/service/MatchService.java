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
import java.util.*;
import java.util.stream.Collectors;

/**
 * Business logic for the match lifecycle: confirm, reject, resolve, and export.
 */
public class MatchService {

    private final MatchRepository     matchRepository;
    private final PostRepository      postRepository;
    private final NotificationService notificationService;

    public MatchService(MatchRepository matchRepository,
                        PostRepository postRepository,
                        NotificationService notificationService) {
        this.matchRepository     = matchRepository;
        this.postRepository      = postRepository;
        this.notificationService = notificationService;
    }

    /**
     * Returns all non-rejected matches for a given post, sorted by score descending.
     * @param postId the post ID
     * @return sorted list of matches
     * @throws PostNotFoundException if the post does not exist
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
     * Returns all matches where the given user is a party (either LOST or FOUND side).
     * Uses a lambda to filter both sides.
     * @param userId the user's ID
     * @return list of the user's matches
     */
    public List<Match> getMatchesForUser(int userId) {
        return matchRepository.findAll().stream()
                .filter(m -> m.getLostPost().getUser()  != null && m.getLostPost().getUser().getUserId()  == userId
                          || m.getFoundPost().getUser() != null && m.getFoundPost().getUser().getUserId() == userId)
                .collect(Collectors.toList());
    }

    /**
     * Records one user's confirmation of a match.
     * When both parties confirm, the match is moved to CONFIRMED and reputation is awarded.
     * @param matchId the match to confirm
     * @param userId  the confirming user's ID
     * @throws InvalidMatchException if the match doesn't exist or the user is not a party
     */
    public void confirmMatch(int matchId, int userId) throws InvalidMatchException {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new InvalidMatchException("Match not found: " + matchId, 2002));

        int user1 = match.getLostPost().getUser() != null  ? match.getLostPost().getUser().getUserId()  : -1;
        int user2 = match.getFoundPost().getUser() != null ? match.getFoundPost().getUser().getUserId() : -2;

        if (userId != user1 && userId != user2) {
            throw new InvalidMatchException("User " + userId + " is not a party to match " + matchId, 2002);
        }

        if (userId == user1) match.setConfirmedByUser1(true);
        if (userId == user2) match.setConfirmedByUser2(true);

        if (match.areBothConfirmed()) {
            match.setMatchStatus(MatchStatus.CONFIRMED);
            if (match.getLostPost().getUser()  != null) match.getLostPost().getUser().addReputation(5);
            if (match.getFoundPost().getUser() != null) match.getFoundPost().getUser().addReputation(5);
            sendNotification(match.getLostPost().getUser(),  match, "Match Confirmed! ✅",
                    "Your match for '" + match.getLostPost().getTitle() + "' was confirmed.");
            sendNotification(match.getFoundPost().getUser(), match, "Match Confirmed! ✅",
                    "Your match for '" + match.getFoundPost().getTitle() + "' was confirmed.");
        }
        matchRepository.update(match);
    }

    /**
     * Marks a match as REJECTED on behalf of a user.
     * @param matchId the match to reject
     * @param userId  the rejecting user's ID
     * @throws InvalidMatchException if the match doesn't exist
     */
    public void rejectMatch(int matchId, int userId) throws InvalidMatchException {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new InvalidMatchException("Match not found: " + matchId, 2002));
        match.setMatchStatus(MatchStatus.REJECTED);
        matchRepository.update(match);
    }

    /**
     * Resolves a CONFIRMED match — marks both posts as MATCHED, awards +10 reputation,
     * and sends success notifications to both parties.
     * @param matchId the match to resolve
     * @throws InvalidMatchException if the match doesn't exist
     */
    public void resolveMatch(int matchId) throws InvalidMatchException {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new InvalidMatchException("Match not found: " + matchId, 2002));
        match.markResolved();
        match.getLostPost().markMatched();
        match.getFoundPost().markMatched();
        postRepository.update(match.getLostPost());
        postRepository.update(match.getFoundPost());
        if (match.getLostPost().getUser()  != null) match.getLostPost().getUser().addReputation(10);
        if (match.getFoundPost().getUser() != null) match.getFoundPost().getUser().addReputation(10);
        matchRepository.update(match);
        sendNotification(match.getLostPost().getUser(),  match, "Item Recovered! 🎉",
                "Your item '" + match.getLostPost().getTitle() + "' has been recovered!");
        sendNotification(match.getFoundPost().getUser(), match, "Item Returned! 🎉",
                "The found item has been successfully returned to its owner.");
    }

    /**
     * Exports all matches for a user to a file.
     * @param userId the user's ID
     * @param format "CSV" or "PDF"
     * @param path   absolute output file path
     * @throws IOException on file write failure
     */
    public void exportMatches(int userId, String format, String path) throws IOException {
        List<Match> matches = getMatchesForUser(userId);
        if (matches.isEmpty()) return;
        for (Match m : matches) {
            if ("CSV".equalsIgnoreCase(format)) m.exportToCSV(path);
            else                                m.exportToPDF(path);
            break; // single file per export call
        }
    }

    /**
     * Returns match statistics for a user using Stream API.
     * @param userId the user's ID
     * @return map with keys: total, suggested, confirmed, resolved, rejected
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

    private void sendNotification(User recipient, Match match, String title, String message) {
        if (recipient == null) return;
        notificationService.createNotification(new Notification(
                0, recipient, match, NotificationType.NEW_MATCH, title, message,
                "/matches/" + match.getMatchId()));
    }
}
