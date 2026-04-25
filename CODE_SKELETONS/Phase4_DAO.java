// ═══════════════════════════════════════════════════════════════════
// DATABASECONNECTION.java  (Singleton)
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.db;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Singleton database connection provider.
 * Reads credentials from application.properties (no hardcoded values).
 */
public class DatabaseConnection {

    private static DatabaseConnection instance;
    private Connection connection;

    private DatabaseConnection() throws SQLException {
        try (InputStream is = getClass().getClassLoader()
                .getResourceAsStream("config/application.properties")) {
            Properties props = new Properties();
            props.load(is);
            String url      = props.getProperty("db.url");
            String username = props.getProperty("db.username");
            String password = props.getProperty("db.password");
            Class.forName(props.getProperty("db.driver"));
            this.connection = DriverManager.getConnection(url, username, password);
        } catch (Exception e) {
            throw new SQLException("Failed to initialise DatabaseConnection: " + e.getMessage(), e);
        }
    }

    /** Returns the singleton instance (thread-safe). */
    public static synchronized DatabaseConnection getInstance() throws SQLException {
        if (instance == null || instance.connection.isClosed()) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    /** Returns the active JDBC Connection. */
    public Connection getConnection() { return connection; }

    /** Closes the underlying connection. */
    public void closeConnection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
// USERDAO.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.dao;

import com.lostfound.db.DatabaseConnection;
import com.lostfound.model.Student;
import com.lostfound.model.User;
import com.lostfound.model.enums.UserType;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC DAO for the users table. Uses PreparedStatement throughout. */
public class UserDAO {

    private Connection conn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    /** Find a user by primary key. */
    public Optional<User> findById(int id) throws SQLException {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRowToUser(rs));
            }
        }
        return Optional.empty();
    }

    /** Find a user by their unique username. */
    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRowToUser(rs));
            }
        }
        return Optional.empty();
    }

    /** Persist a new user record (INSERT). */
    public void save(User user) throws SQLException {
        String sql = "INSERT INTO users(username, password_hash, email, full_name, phone, "
                   + "user_type, reputation, is_active, session_token) VALUES(?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getEmail());
            ps.setString(4, user.getFullName());
            ps.setString(5, user.getPhone());
            ps.setString(6, user.getUserType().name());
            ps.setInt   (7, user.getReputation());
            ps.setBoolean(8, user.isActive());
            ps.setString(9, user.getSessionToken());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) user.setUserId(keys.getInt(1));
            }
        }
    }

    /** Update an existing user record (UPDATE). */
    public void update(User user) throws SQLException {
        String sql = "UPDATE users SET password_hash=?, email=?, full_name=?, phone=?, "
                   + "reputation=?, is_active=?, session_token=? WHERE user_id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, user.getPasswordHash());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getFullName());
            ps.setString(4, user.getPhone());
            ps.setInt   (5, user.getReputation());
            ps.setBoolean(6, user.isActive());
            ps.setString(7, user.getSessionToken());
            ps.setInt   (8, user.getUserId());
            ps.executeUpdate();
        }
    }

    /** Return all users. */
    public List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users";
        try (Statement st = conn().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) users.add(mapRowToUser(rs));
        }
        return users;
    }

    /** Delete a user by ID. */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM users WHERE user_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** Maps a ResultSet row to a User object. */
    private User mapRowToUser(ResultSet rs) throws SQLException {
        UserType type = UserType.valueOf(rs.getString("user_type"));
        // For simplicity return Student; Admin mapping requires JOIN to admins table
        Student s = new Student(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("email"),
                rs.getString("full_name"),
                "", "", 1     // enrollment, dept, semester loaded separately
        );
        s.setPhone(rs.getString("phone"));
        s.setReputation(rs.getInt("reputation"));
        s.setActive(rs.getBoolean("is_active"));
        s.setSessionToken(rs.getString("session_token"));
        return s;
    }
}

// ═══════════════════════════════════════════════════════════════════
// POSTDAO.java
// ═══════════════════════════════════════════════════════════════════
package com.lostfound.dao;

import com.lostfound.db.DatabaseConnection;
import com.lostfound.model.LostPost;
import com.lostfound.model.Post;
import com.lostfound.model.enums.PostStatus;
import com.lostfound.model.enums.PostType;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC DAO for the posts table. Uses PreparedStatement throughout. */
public class PostDAO {

    private Connection conn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    public Optional<Post> findById(int id) throws SQLException {
        String sql = "SELECT * FROM posts WHERE post_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRowToPost(rs));
            }
        }
        return Optional.empty();
    }

    public List<Post> findByUser(int userId) throws SQLException {
        List<Post> posts = new ArrayList<>();
        String sql = "SELECT * FROM posts WHERE user_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) posts.add(mapRowToPost(rs));
            }
        }
        return posts;
    }

    public List<Post> findActive() throws SQLException {
        List<Post> posts = new ArrayList<>();
        String sql = "SELECT * FROM posts WHERE post_status = 'ACTIVE'";
        try (Statement st = conn().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) posts.add(mapRowToPost(rs));
        }
        return posts;
    }

    public List<Post> findByCategory(String category) throws SQLException {
        List<Post> posts = new ArrayList<>();
        String sql = "SELECT * FROM posts WHERE item_category = ? AND post_status = 'ACTIVE'";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, category);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) posts.add(mapRowToPost(rs));
            }
        }
        return posts;
    }

    /** Full-text search using MySQL MATCH...AGAINST on keywords + description. */
    public List<Post> searchFullText(String keyword) throws SQLException {
        List<Post> posts = new ArrayList<>();
        String sql = "SELECT * FROM posts WHERE MATCH(keywords, description) AGAINST(? IN BOOLEAN MODE)"
                   + " AND post_status = 'ACTIVE'";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, keyword + "*");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) posts.add(mapRowToPost(rs));
            }
        }
        return posts;
    }

    public void save(Post post) throws SQLException {
        String sql = "INSERT INTO posts(user_id, post_type, title, description, item_category, "
                   + "item_color, item_brand, location_name, location_lat, location_lng, "
                   + "date_occurred, keywords, image_path, post_status, view_count) "
                   + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, post.getUser().getUserId());
            ps.setString(2, post.getPostType().name());
            ps.setString(3, post.getTitle());
            ps.setString(4, post.getDescription());
            ps.setString(5, post.getItemCategory());
            ps.setString(6, post.getItemColor());
            ps.setString(7, post.getItemBrand());
            ps.setString(8, post.getLocationName());
            ps.setDouble(9, post.getLocationLat());
            ps.setDouble(10, post.getLocationLng());
            ps.setDate  (11, Date.valueOf(post.getDateOccurred()));
            ps.setString(12, String.join(",", post.getKeywords()));
            ps.setString(13, post.getImagePath());
            ps.setString(14, post.getPostStatus().name());
            ps.setInt   (15, post.getViewCount());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) post.setPostId(keys.getInt(1));
            }
        }
    }

    public void update(Post post) throws SQLException {
        String sql = "UPDATE posts SET post_status=?, view_count=?, item_color=?, "
                   + "item_brand=?, location_name=?, keywords=? WHERE post_id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, post.getPostStatus().name());
            ps.setInt   (2, post.getViewCount());
            ps.setString(3, post.getItemColor());
            ps.setString(4, post.getItemBrand());
            ps.setString(5, post.getLocationName());
            ps.setString(6, String.join(",", post.getKeywords()));
            ps.setInt   (7, post.getPostId());
            ps.executeUpdate();
        }
    }

    public List<Post> findAll() throws SQLException {
        List<Post> posts = new ArrayList<>();
        try (Statement st = conn().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM posts")) {
            while (rs.next()) posts.add(mapRowToPost(rs));
        }
        return posts;
    }

    /** Maps a single ResultSet row to a Post (returns LostPost or FoundPost). */
    private Post mapRowToPost(ResultSet rs) throws SQLException {
        PostType type = PostType.valueOf(rs.getString("post_type"));
        // User is partially constructed here; full user loaded separately in service layer
        LostPost p = new LostPost(
                rs.getInt("post_id"),
                rs.getString("title"),
                rs.getString("description"),
                null,                          // user resolved by service
                rs.getString("item_category"),
                rs.getString("location_name"),
                rs.getDate("date_occurred").toLocalDate()
        );
        p.setPostId(rs.getInt("post_id"));
        p.setItemColor(rs.getString("item_color"));
        p.setItemBrand(rs.getString("item_brand"));
        p.setLocationLat(rs.getDouble("location_lat"));
        p.setLocationLng(rs.getDouble("location_lng"));
        p.setPostStatus(PostStatus.valueOf(rs.getString("post_status")));
        // keywords stored as CSV in DB
        String kwStr = rs.getString("keywords");
        if (kwStr != null) {
            for (String kw : kwStr.split(",")) p.getKeywords().add(kw.trim());
        }
        return p;
    }
}
