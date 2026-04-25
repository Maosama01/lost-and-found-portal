package com.lostfound.algorithm;

import com.lostfound.interfaces.Matchable;
import com.lostfound.model.Post;

import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Implements the 5-factor weighted similarity algorithm for matching
 * LOST posts with FOUND posts.
 *
 * Score formula (0–100):
 *   score = 35% × keywordScore
 *         + 25% × categoryScore
 *         + 20% × locationScore
 *         + 15% × colorScore
 *         +  5% × timeScore
 *
 * A match is valid if score >= 65.0 (configurable via MIN_THRESHOLD).
 */
public class MatchingAlgorithm implements Matchable<Post, Double> {

    // ── Algorithm weights (must sum to 1.0) ──────────────────────
    public static final double KEYWORD_WEIGHT  = 0.35;
    public static final double CATEGORY_WEIGHT = 0.25;
    public static final double LOCATION_WEIGHT = 0.20;
    public static final double COLOR_WEIGHT    = 0.15;
    public static final double TIME_WEIGHT     = 0.05;

    public static final double MIN_THRESHOLD   = 65.0;
    public static final double EARTH_RADIUS_KM = 6371.0;
    public static final double MAX_DISTANCE_KM = 5.0;
    public static final int    MAX_DAYS        = 30;

    /** Color family groups for fuzzy matching. */
    private static final Map<String, Set<String>> COLOR_FAMILIES = new HashMap<>();

    static {
        COLOR_FAMILIES.put("dark",   new HashSet<>(Arrays.asList("black","charcoal","dark","navy","darkblue")));
        COLOR_FAMILIES.put("light",  new HashSet<>(Arrays.asList("white","cream","beige","silver","ivory")));
        COLOR_FAMILIES.put("red",    new HashSet<>(Arrays.asList("red","maroon","crimson","pink","rose")));
        COLOR_FAMILIES.put("blue",   new HashSet<>(Arrays.asList("blue","navy","royal","sky","cobalt")));
        COLOR_FAMILIES.put("green",  new HashSet<>(Arrays.asList("green","olive","lime","forest","mint")));
        COLOR_FAMILIES.put("yellow", new HashSet<>(Arrays.asList("yellow","gold","amber","orange")));
        COLOR_FAMILIES.put("brown",  new HashSet<>(Arrays.asList("brown","tan","coffee","chocolate")));
        COLOR_FAMILIES.put("grey",   new HashSet<>(Arrays.asList("grey","gray","ash","silver")));
    }

    /**
     * Calculates the overall similarity score between two posts.
     * Returns a value between 0.0 and 100.0.
     * @param post1 the first post (typically LOST)
     * @param post2 the second post (typically FOUND)
     * @return similarity score 0–100
     */
    @Override
    public Double calculateSimilarity(Post post1, Post post2) {
        double kwScore  = calculateKeywordScore(post1, post2);
        double catScore = calculateCategoryScore(post1, post2);
        double locScore = calculateLocationScore(post1, post2);
        double colScore = calculateColorScore(post1, post2);
        double tmScore  = calculateTimeScore(post1, post2);

        double raw = (KEYWORD_WEIGHT  * kwScore)
                   + (CATEGORY_WEIGHT * catScore)
                   + (LOCATION_WEIGHT * locScore)
                   + (COLOR_WEIGHT    * colScore)
                   + (TIME_WEIGHT     * tmScore);

        return Math.round(raw * 10000.0) / 100.0; // round to 2 decimal places, 0–100 scale
    }

    /**
     * Returns true if the score meets the minimum threshold (65%).
     * @param score the similarity score to evaluate
     * @return true if valid match
     */
    @Override
    public boolean isValidMatch(Double score) {
        return score >= MIN_THRESHOLD;
    }

    /**
     * Builds a human-readable explanation of why two posts were matched.
     * @param post1 first post
     * @param post2 second post
     * @return descriptive match reason string
     */
    public String buildMatchReason(Post post1, Post post2) {
        StringBuilder sb = new StringBuilder();
        double kwScore  = calculateKeywordScore(post1, post2);
        double catScore = calculateCategoryScore(post1, post2);
        double locScore = calculateLocationScore(post1, post2);
        double colScore = calculateColorScore(post1, post2);

        sb.append(String.format("Keywords: %.0f%%, ", kwScore * 100));
        sb.append(String.format("Category: %s, ", catScore == 1.0 ? "match" : "no match"));
        sb.append(String.format("Location: %.0f%%, ", locScore * 100));
        sb.append(String.format("Color: %.0f%%", colScore * 100));
        return sb.toString();
    }

    // ── Sub-score calculators ─────────────────────────────────────

    /**
     * Keyword score (0–1): average pairwise Levenshtein similarity across keyword sets.
     */
    private double calculateKeywordScore(Post p1, Post p2) {
        Set<String> kw1 = p1.getKeywords();
        Set<String> kw2 = p2.getKeywords();
        if (kw1.isEmpty() || kw2.isEmpty()) return 0.0;

        double total = 0.0;
        for (String k1 : kw1) {
            double best = 0.0;
            for (String k2 : kw2) {
                int maxLen = Math.max(k1.length(), k2.length());
                if (maxLen == 0) continue;
                double sim = 1.0 - (double) levenshteinDistance(k1, k2) / maxLen;
                if (sim > best) best = sim;
            }
            total += best;
        }
        return total / kw1.size();
    }

    /** Category score (0 or 1): exact category match. */
    private double calculateCategoryScore(Post p1, Post p2) {
        if (p1.getItemCategory() == null || p2.getItemCategory() == null) return 0.5;
        return p1.getItemCategory().equalsIgnoreCase(p2.getItemCategory()) ? 1.0 : 0.0;
    }

    /** Location score (0–1): based on Haversine distance, up to MAX_DISTANCE_KM. */
    private double calculateLocationScore(Post p1, Post p2) {
        if (p1.getLocationLat() == 0 && p1.getLocationLng() == 0) return 0.5;
        if (p2.getLocationLat() == 0 && p2.getLocationLng() == 0) return 0.5;
        double km = haversineDistance(
                p1.getLocationLat(), p1.getLocationLng(),
                p2.getLocationLat(), p2.getLocationLng());
        return Math.max(0.0, 1.0 - km / MAX_DISTANCE_KM);
    }

    /** Color score (0–1): fuzzy match using color family groups. */
    private double calculateColorScore(Post p1, Post p2) {
        String c1 = p1.getItemColor();
        String c2 = p2.getItemColor();
        if (c1 == null || c2 == null) return 0.5;
        c1 = c1.toLowerCase().replaceAll("\\s+", "");
        c2 = c2.toLowerCase().replaceAll("\\s+", "");
        if (c1.equals(c2) || c1.contains(c2) || c2.contains(c1)) return 1.0;
        for (Set<String> family : COLOR_FAMILIES.values()) {
            boolean has1 = family.stream().anyMatch(c1::contains);
            boolean has2 = family.stream().anyMatch(c2::contains);
            if (has1 && has2) return 0.8;
        }
        return 0.0;
    }

    /** Time score (0–1): based on days between the two post dates, up to MAX_DAYS. */
    private double calculateTimeScore(Post p1, Post p2) {
        if (p1.getDateOccurred() == null || p2.getDateOccurred() == null) return 0.5;
        long days = Math.abs(ChronoUnit.DAYS.between(p1.getDateOccurred(), p2.getDateOccurred()));
        return Math.max(0.0, 1.0 - (double) days / MAX_DAYS);
    }

    // ── Utility methods ───────────────────────────────────────────

    /**
     * Computes the Levenshtein (edit) distance between two strings.
     * Uses dynamic programming with an O(n×m) DP table.
     * @param s1 first string
     * @param s2 second string
     * @return minimum edit distance
     */
    public int levenshteinDistance(String s1, String s2) {
        int m = s1.length(), n = s2.length();
        int[][] dp = new int[m + 1][n + 1];
        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (s1.charAt(i - 1) == s2.charAt(j - 1)) dp[i][j] = dp[i-1][j-1];
                else dp[i][j] = 1 + Math.min(dp[i-1][j-1], Math.min(dp[i-1][j], dp[i][j-1]));
            }
        }
        return dp[m][n];
    }

    /**
     * Computes the great-circle distance between two GPS coordinates (Haversine formula).
     * @param lat1 latitude of point 1 (degrees)
     * @param lng1 longitude of point 1 (degrees)
     * @param lat2 latitude of point 2 (degrees)
     * @param lng2 longitude of point 2 (degrees)
     * @return distance in kilometres
     */
    public double haversineDistance(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
