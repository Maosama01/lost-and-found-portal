package com.lostfound.dao;

import com.lostfound.db.DatabaseConnection;
import com.lostfound.model.Message;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for the messages table.
 */
public class MessageDAO {

    private Connection getConn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    public List<Message> findByMatch(int matchId) throws SQLException {
        List<Message> msgs = new ArrayList<>();
        String sql = "SELECT * FROM messages WHERE match_id = ? ORDER BY created_at ASC";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, matchId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) msgs.add(mapRowToMessage(rs));
            }
        }
        return msgs;
    }

    public void save(Message msg) throws SQLException {
        String sql = "INSERT INTO messages(match_id,sender_id,receiver_id,content,is_read) VALUES(?,?,?,?,?)";
        try (PreparedStatement ps = getConn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt    (1, msg.getMatch().getMatchId());
            ps.setInt    (2, msg.getSender().getUserId());
            ps.setInt    (3, msg.getReceiver().getUserId());
            ps.setString (4, msg.getContent());
            ps.setBoolean(5, msg.isRead());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) msg.setMessageId(keys.getInt(1));
            }
        }
    }

    public void update(Message msg) throws SQLException {
        String sql = "UPDATE messages SET is_read=?,read_at=? WHERE message_id=?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setBoolean  (1, msg.isRead());
            ps.setTimestamp(2, msg.getReadAt() != null ? Timestamp.valueOf(msg.getReadAt()) : null);
            ps.setInt      (3, msg.getMessageId());
            ps.executeUpdate();
        }
    }

    private Message mapRowToMessage(ResultSet rs) throws SQLException {
        Message m = new Message(
                rs.getInt("message_id"),
                null,   // match resolved by service layer
                null,   // sender resolved by service layer
                null,   // receiver resolved by service layer
                rs.getString("content")
        );
        m.setMessageId(rs.getInt("message_id"));
        if (rs.getBoolean("is_read")) m.markAsRead();
        return m;
    }
}
