package com.lostfound.dao;

import com.lostfound.db.DatabaseConnection;
import com.lostfound.model.FoundPost;
import com.lostfound.model.LostPost;
import com.lostfound.model.Match;
import com.lostfound.model.enums.MatchStatus;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for the matches table.
 */
public class MatchDAO {

    private Connection getConn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    public Optional<Match> findById(int id) throws SQLException {
        String sql = "SELECT * FROM matches WHERE match_id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRowToMatch(rs));
            }
        }
        return Optional.empty();
    }

    /** Returns all matches where the given post_id appears as either lost or found. */
    public List<Match> findByPost(int postId) throws SQLException {
        List<Match> matches = new ArrayList<>();
        String sql = "SELECT * FROM matches WHERE lost_post_id = ? OR found_post_id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, postId);
            ps.setInt(2, postId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) matches.add(mapRowToMatch(rs));
            }
        }
        return matches;
    }

    /** Returns all matches in SUGGESTED status (awaiting confirmation). */
    public List<Match> findUnconfirmed() throws SQLException {
        List<Match> matches = new ArrayList<>();
        String sql = "SELECT * FROM matches WHERE match_status = 'SUGGESTED'";
        try (Statement st = getConn().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) matches.add(mapRowToMatch(rs));
        }
        return matches;
    }

    public void save(Match match) throws SQLException {
        String sql = "INSERT INTO matches(lost_post_id,found_post_id,match_score,match_reason,"
                   + "algorithm_version,match_status,confirmed_by_user1,confirmed_by_user2) "
                   + "VALUES(?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = getConn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt    (1, match.getLostPost().getPostId());
            ps.setInt    (2, match.getFoundPost().getPostId());
            ps.setDouble (3, match.getMatchScore());
            ps.setString (4, match.getMatchReason());
            ps.setString (5, match.getAlgorithmVersion());
            ps.setString (6, match.getMatchStatus().name());
            ps.setBoolean(7, match.isConfirmedByUser1());
            ps.setBoolean(8, match.isConfirmedByUser2());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) match.setMatchId(keys.getInt(1));
            }
        }
    }

    public void update(Match match) throws SQLException {
        String sql = "UPDATE matches SET match_status=?,confirmed_by_user1=?,"
                   + "confirmed_by_user2=?,resolved_at=? WHERE match_id=?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString  (1, match.getMatchStatus().name());
            ps.setBoolean (2, match.isConfirmedByUser1());
            ps.setBoolean (3, match.isConfirmedByUser2());
            ps.setTimestamp(4, match.getResolvedAt() != null
                    ? Timestamp.valueOf(match.getResolvedAt()) : null);
            ps.setInt     (5, match.getMatchId());
            ps.executeUpdate();
        }
    }

    public List<Match> findAll() throws SQLException {
        List<Match> matches = new ArrayList<>();
        try (Statement st = getConn().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM matches")) {
            while (rs.next()) matches.add(mapRowToMatch(rs));
        }
        return matches;
    }

    /**
     * Maps a ResultSet row to a Match with stub posts (IDs only).
     * Full post objects must be resolved by the service layer.
     */
    private Match mapRowToMatch(ResultSet rs) throws SQLException {
        LostPost  lp = new LostPost(rs.getInt("lost_post_id"),  "","", null, "","", java.time.LocalDate.now());
        FoundPost fp = new FoundPost(rs.getInt("found_post_id"), "","", null, "","", java.time.LocalDate.now());
        Match match = new Match(
                rs.getInt("match_id"), lp, fp,
                rs.getDouble("match_score"),
                rs.getString("match_reason")
        );
        match.setMatchStatus(MatchStatus.valueOf(rs.getString("match_status")));
        match.setConfirmedByUser1(rs.getBoolean("confirmed_by_user1"));
        match.setConfirmedByUser2(rs.getBoolean("confirmed_by_user2"));
        match.setAlgorithmVersion(rs.getString("algorithm_version"));
        Timestamp resolvedAt = rs.getTimestamp("resolved_at");
        if (resolvedAt != null) match.setMatchId(match.getMatchId()); // resolved_at is read-only via markResolved()
        return match;
    }
}
