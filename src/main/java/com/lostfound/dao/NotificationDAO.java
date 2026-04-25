package com.lostfound.dao;

import com.lostfound.db.DatabaseConnection;
import com.lostfound.model.Notification;
import com.lostfound.model.enums.NotificationType;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for the notifications table.
 */
public class NotificationDAO {

    private Connection getConn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    public Optional<Notification> findById(int id) throws SQLException {
        String sql = "SELECT * FROM notifications WHERE notification_id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRowToNotification(rs));
            }
        }
        return Optional.empty();
    }

    public List<Notification> findByUser(int userId) throws SQLException {
        List<Notification> notifs = new ArrayList<>();
        String sql = "SELECT * FROM notifications WHERE user_id = ? ORDER BY created_at DESC";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) notifs.add(mapRowToNotification(rs));
            }
        }
        return notifs;
    }

    public List<Notification> findUnread(int userId) throws SQLException {
        List<Notification> notifs = new ArrayList<>();
        String sql = "SELECT * FROM notifications WHERE user_id = ? AND is_read = FALSE ORDER BY created_at DESC";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) notifs.add(mapRowToNotification(rs));
            }
        }
        return notifs;
    }

    public void save(Notification notif) throws SQLException {
        String sql = "INSERT INTO notifications(user_id,match_id,notif_type,title,message,is_read,action_url) "
                   + "VALUES(?,?,?,?,?,?,?)";
        try (PreparedStatement ps = getConn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt    (1, notif.getRecipient().getUserId());
            if (notif.getMatch() != null) ps.setInt(2, notif.getMatch().getMatchId());
            else ps.setNull(2, Types.INTEGER);
            ps.setString (3, notif.getNotifType().name());
            ps.setString (4, notif.getTitle());
            ps.setString (5, notif.getMessage());
            ps.setBoolean(6, notif.isRead());
            ps.setString (7, notif.getActionUrl());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) notif.setNotificationId(keys.getInt(1));
            }
        }
    }

    public void update(Notification notif) throws SQLException {
        String sql = "UPDATE notifications SET is_read=?,read_at=? WHERE notification_id=?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setBoolean  (1, notif.isRead());
            ps.setTimestamp(2, notif.getReadAt() != null ? Timestamp.valueOf(notif.getReadAt()) : null);
            ps.setInt      (3, notif.getNotificationId());
            ps.executeUpdate();
        }
    }

    private Notification mapRowToNotification(ResultSet rs) throws SQLException {
        Notification n = new Notification(
                rs.getInt("notification_id"),
                null,    // recipient resolved by service layer
                null,    // match resolved by service layer
                NotificationType.valueOf(rs.getString("notif_type")),
                rs.getString("title"),
                rs.getString("message"),
                rs.getString("action_url")
        );
        n.setNotificationId(rs.getInt("notification_id"));
        if (rs.getBoolean("is_read")) n.markAsRead();
        return n;
    }
}
