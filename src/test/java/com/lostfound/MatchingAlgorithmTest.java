package com.lostfound;

import com.lostfound.algorithm.MatchingAlgorithm;
import com.lostfound.model.LostPost;
import com.lostfound.model.FoundPost;
import com.lostfound.model.Student;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.*;

/**
 * Unit tests for the MatchingAlgorithm.
 * No database required — pure algorithm logic only.
 */
public class MatchingAlgorithmTest {

    private MatchingAlgorithm algorithm;
    private Student           testUser;

    @Before
    public void setUp() {
        algorithm = new MatchingAlgorithm();
        testUser  = new Student(1, "tester", "hash", "t@test.com", "Test User", "EN001", "CS", 4);
    }

    /** Identical posts should score >= 90%. */
    @Test
    public void testHighScoreForIdenticalPosts() {
        LostPost  lost  = new LostPost(1, "Black iPhone 12", "Lost my black iPhone 12 near library",
                testUser, "Electronics", "Library", LocalDate.now());
        FoundPost found = new FoundPost(2, "Black iPhone 12", "Found a black iPhone 12 near library",
                testUser, "Electronics", "Library", LocalDate.now());
        lost.setItemColor("black");
        found.setItemColor("black");
        lost.setLocationLat(28.704); lost.setLocationLng(77.102);
        found.setLocationLat(28.704); found.setLocationLng(77.102);

        Double score = algorithm.calculateSimilarity(lost, found);
        System.out.println("Identical post score: " + score);
        assertTrue("Score should be >= 90 for identical posts", score >= 90.0);
    }

    /** Different category posts should score below the 65% threshold. */
    @Test
    public void testLowScoreForDifferentCategory() {
        LostPost  lost  = new LostPost(1, "Lost my wallet", "Lost brown wallet near cafeteria",
                testUser, "Wallet", "Cafeteria", LocalDate.now());
        FoundPost found = new FoundPost(2, "Found a textbook", "Found a blue textbook in lab",
                testUser, "Book", "Lab", LocalDate.now().minusDays(10));

        Double score = algorithm.calculateSimilarity(lost, found);
        System.out.println("Different category score: " + score);
        assertFalse("Different category posts should not be a valid match", algorithm.isValidMatch(score));
    }

    /** Score should meet threshold for similar (not identical) posts. */
    @Test
    public void testMediumScoreForSimilarPosts() {
        LostPost  lost  = new LostPost(1, "iPhone lost near library",
                "Lost my black iphone near the library block yesterday",
                testUser, "Electronics", "Library", LocalDate.now().minusDays(1));
        FoundPost found = new FoundPost(2, "Found iPhone",
                "Found a black apple iphone near the library",
                testUser, "Electronics", "Library", LocalDate.now());
        lost.setItemColor("black"); found.setItemColor("black");
        lost.setLocationLat(28.704); lost.setLocationLng(77.102);
        found.setLocationLat(28.705); found.setLocationLng(77.103);

        Double score = algorithm.calculateSimilarity(lost, found);
        System.out.println("Similar post score: " + score);
        assertTrue("Similar posts should produce a valid match", algorithm.isValidMatch(score));
    }

    /** Levenshtein distance of identical strings should be 0. */
    @Test
    public void testLevenshteinDistanceIdentical() {
        assertEquals(0, algorithm.levenshteinDistance("iphone", "iphone"));
    }

    /** Levenshtein distance of empty strings. */
    @Test
    public void testLevenshteinDistanceEmpty() {
        assertEquals(5, algorithm.levenshteinDistance("hello", ""));
        assertEquals(5, algorithm.levenshteinDistance("", "hello"));
    }

    /** Haversine distance between same coordinates should be 0. */
    @Test
    public void testHaversineSamePoint() {
        double km = algorithm.haversineDistance(28.7041, 77.1025, 28.7041, 77.1025);
        assertEquals(0.0, km, 0.001);
    }

    /** Haversine distance between two real Delhi locations (~1km). */
    @Test
    public void testHaversineDistance() {
        double km = algorithm.haversineDistance(28.7041, 77.1025, 28.7070, 77.1010);
        assertTrue("Distance should be greater than 0", km > 0);
        assertTrue("Distance should be within 5 km", km < 5.0);
        System.out.println("Haversine test distance: " + km + " km");
    }

    /** Match reason string should not be null or empty. */
    @Test
    public void testMatchReasonNotEmpty() {
        LostPost  lost  = new LostPost(1, "Lost wallet", "Lost my wallet near cafeteria",
                testUser, "Wallet", "Cafeteria", LocalDate.now());
        FoundPost found = new FoundPost(2, "Found wallet", "Found a wallet near cafeteria",
                testUser, "Wallet", "Cafeteria", LocalDate.now());
        String reason = algorithm.buildMatchReason(lost, found);
        assertNotNull("Match reason should not be null", reason);
        assertFalse("Match reason should not be empty", reason.isEmpty());
        System.out.println("Match reason: " + reason);
    }

    /** isValidMatch threshold boundary: exactly 65.0 should be valid. */
    @Test
    public void testThresholdBoundary() {
        assertTrue(algorithm.isValidMatch(65.0));
        assertFalse(algorithm.isValidMatch(64.99));
    }
}
