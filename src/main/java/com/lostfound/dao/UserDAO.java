package com.lostfound.dao;

import com.lostfound.db.DatabaseConnection;
import com.lostfound.model.Admin;
import com.lostfound.model.Student;
import com.lostfound.model.User;
import com.lostfound.model.enums.UserType;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for the users table.
 * All SQL uses PreparedStatement to prevent SQL injection.
 */
public class UserDAO {

    private Connection getConn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Finds a user by their primary key.
     * @param id the user_id
     * @return Optional containing the user if found
     * @throws SQLException on database error
     */
    public Optional<User> findById(int id) throws SQLException {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRowToUser(rs));
            }
        }
        return Optional.empty();
    }

    /**
     * Finds a user by their unique username.
     * @param username the login username
     * @return Optional containing the user if found
     * @throws SQLException on database error
     */
    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRowToUser(rs));
            }
        }
        return Optional.empty();
    }

    /**
     * Persists a new user record and updates the entity's ID.
     * @param user the user to save
     * @throws SQLException on database error
     */
    public void save(User user) throws SQLException {
        String sql = "INSERT INTO users(username,password_hash,email,full_name,phone,"
                   + "user_type,reputation,is_active,session_token) VALUES(?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = getConn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString (1, user.getUsername());
            ps.setString (2, user.getPasswordHash());
            ps.setString (3, user.getEmail());
            ps.setString (4, user.getFullName());
            ps.setString (5, user.getPhone());
            ps.setString (6, user.getUserType().name());
            ps.setInt    (7, user.getReputation());
            ps.setBoolean(8, user.isActive());
            ps.setString (9, user.getSessionToken());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) user.setUserId(keys.getInt(1));
            }
        }
    }

    /**
     * Updates an existing user record.
     * @param user the user with updated fields
     * @throws SQLException on database error
     */
    public void update(User user) throws SQLException {
        String sql = "UPDATE users SET password_hash=?,email=?,full_name=?,phone=?,"
                   + "reputation=?,is_active=?,session_token=? WHERE user_id=?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString (1, user.getPasswordHash());
            ps.setString (2, user.getEmail());
            ps.setString (3, user.getFullName());
            ps.setString (4, user.getPhone());
            ps.setInt    (5, user.getReputation());
            ps.setBoolean(6, user.isActive());
            ps.setString (7, user.getSessionToken());
            ps.setInt    (8, user.getUserId());
            ps.executeUpdate();
        }
    }

    /**
     * Returns all users in the database.
     * @return list of all users
     * @throws SQLException on database error
     */
    public List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users";
        try (Statement st = getConn().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) users.add(mapRowToUser(rs));
        }
        return users;
    }

    /**
     * Deletes a user by ID.
     * @param id the user_id to delete
     * @return true if a row was deleted
     * @throws SQLException on database error
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM users WHERE user_id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Maps a single ResultSet row to a User instance.
     * Returns a Student by default; Admin mapping requires a JOIN to the admins table.
     */
    private User mapRowToUser(ResultSet rs) throws SQLException {
        UserType type = UserType.valueOf(rs.getString("user_type"));
        User user;
        if (type == UserType.ADMIN) {
            user = new Admin(
                    rs.getInt("user_id"),
                    rs.getString("username"),
                    rs.getString("password_hash"),
                    rs.getString("email"),
                    rs.getString("full_name"),
                    ""   // adminCode loaded separately via JOIN if needed
            );
        } else {
            user = new Student(
                    rs.getInt("user_id"),
                    rs.getString("username"),
                    rs.getString("password_hash"),
                    rs.getString("email"),
                    rs.getString("full_name"),
                    "", "", 1   // enrollment/dept/semester loaded separately
            );
        }
        user.setPhone(rs.getString("phone"));
        user.setReputation(rs.getInt("reputation"));
        user.setActive(rs.getBoolean("is_active"));
        user.setSessionToken(rs.getString("session_token"));
        return user;
    }
}
