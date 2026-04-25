package com.lostfound.dao;

import com.lostfound.db.DatabaseConnection;
import com.lostfound.model.LostPost;
import com.lostfound.model.Post;
import com.lostfound.model.enums.PostStatus;
import com.lostfound.model.enums.PostType;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for the posts table.
 * All SQL uses PreparedStatement to prevent SQL injection.
 */
public class PostDAO {

    private Connection getConn() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Finds a post by primary key.
     * @param id the post_id
     * @return Optional containing the post if found
     * @throws SQLException on database error
     */
    public Optional<Post> findById(int id) throws SQLException {
        String sql = "SELECT * FROM posts WHERE post_id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRowToPost(rs));
            }
        }
        return Optional.empty();
    }

    /**
     * Returns all posts belonging to a specific user.
     * @param userId the user_id to filter by
     * @return list of the user's posts
     * @throws SQLException on database error
     */
    public List<Post> findByUser(int userId) throws SQLException {
        List<Post> posts = new ArrayList<>();
        String sql = "SELECT * FROM posts WHERE user_id = ? ORDER BY created_at DESC";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) posts.add(mapRowToPost(rs));
            }
        }
        return posts;
    }

    /**
     * Returns all posts with ACTIVE status.
     * @return list of active posts
     * @throws SQLException on database error
     */
    public List<Post> findActive() throws SQLException {
        List<Post> posts = new ArrayList<>();
        String sql = "SELECT * FROM posts WHERE post_status = 'ACTIVE' ORDER BY created_at DESC";
        try (Statement st = getConn().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) posts.add(mapRowToPost(rs));
        }
        return posts;
    }

    /**
     * Returns active posts filtered by category.
     * @param category the item category string
     * @return filtered list of posts
     * @throws SQLException on database error
     */
    public List<Post> findByCategory(String category) throws SQLException {
        List<Post> posts = new ArrayList<>();
        String sql = "SELECT * FROM posts WHERE item_category = ? AND post_status = 'ACTIVE'";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, category);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) posts.add(mapRowToPost(rs));
            }
        }
        return posts;
    }

    /**
     * Returns active posts by type (LOST or FOUND).
     * @param type the PostType to filter by
     * @return filtered list
     * @throws SQLException on database error
     */
    public List<Post> findByType(PostType type) throws SQLException {
        List<Post> posts = new ArrayList<>();
        String sql = "SELECT * FROM posts WHERE post_type = ? AND post_status = 'ACTIVE'";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) posts.add(mapRowToPost(rs));
            }
        }
        return posts;
    }

    /**
     * Performs full-text search on keywords and description columns.
     * Uses MySQL MATCH...AGAINST for relevance-ranked results.
     * @param keyword the search term
     * @return list of matching active posts
     * @throws SQLException on database error
     */
    public List<Post> searchFullText(String keyword) throws SQLException {
        List<Post> posts = new ArrayList<>();
        String sql = "SELECT * FROM posts WHERE "
                   + "MATCH(keywords, description, title) AGAINST(? IN BOOLEAN MODE) "
                   + "AND post_status = 'ACTIVE'";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, keyword + "*");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) posts.add(mapRowToPost(rs));
            }
        }
        return posts;
    }

    /**
     * Saves a new post and updates the entity's generated ID.
     * @param post the post to persist
     * @throws SQLException on database error
     */
    public void save(Post post) throws SQLException {
        String sql = "INSERT INTO posts(user_id,post_type,title,description,item_category,"
                   + "item_color,item_brand,location_name,location_lat,location_lng,"
                   + "date_occurred,keywords,image_path,post_status,view_count) "
                   + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = getConn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt   (1,  post.getUser().getUserId());
            ps.setString(2,  post.getPostType().name());
            ps.setString(3,  post.getTitle());
            ps.setString(4,  post.getDescription());
            ps.setString(5,  post.getItemCategory());
            ps.setString(6,  post.getItemColor());
            ps.setString(7,  post.getItemBrand());
            ps.setString(8,  post.getLocationName());
            ps.setDouble(9,  post.getLocationLat());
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

    /**
     * Updates an existing post record.
     * @param post the post with updated fields
     * @throws SQLException on database error
     */
    public void update(Post post) throws SQLException {
        String sql = "UPDATE posts SET post_status=?,view_count=?,item_color=?,"
                   + "item_brand=?,location_name=?,keywords=?,updated_at=NOW() WHERE post_id=?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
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

    /**
     * Returns all posts (all types and statuses) from the database.
     * @return list of all posts
     * @throws SQLException on database error
     */
    public List<Post> findAll() throws SQLException {
        List<Post> posts = new ArrayList<>();
        try (Statement st = getConn().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM posts")) {
            while (rs.next()) posts.add(mapRowToPost(rs));
        }
        return posts;
    }

    /**
     * Deletes a post by its ID.
     * @param id the post_id to delete
     * @return true if a row was deleted
     * @throws SQLException on database error
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM posts WHERE post_id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Maps a single ResultSet row to a Post instance (LostPost by default).
     * The user object is set to null here; the service layer resolves it via UserDAO.
     */
    private Post mapRowToPost(ResultSet rs) throws SQLException {
        PostType type = PostType.valueOf(rs.getString("post_type"));
        Post post;
        if (type == PostType.LOST) {
            post = new LostPost(
                    rs.getInt("post_id"),
                    rs.getString("title"),
                    rs.getString("description"),
                    null,   // user resolved by service layer
                    rs.getString("item_category"),
                    rs.getString("location_name"),
                    rs.getDate("date_occurred").toLocalDate()
            );
        } else {
            post = new com.lostfound.model.FoundPost(
                    rs.getInt("post_id"),
                    rs.getString("title"),
                    rs.getString("description"),
                    null,
                    rs.getString("item_category"),
                    rs.getString("location_name"),
                    rs.getDate("date_occurred").toLocalDate()
            );
        }
        post.setItemColor(rs.getString("item_color"));
        post.setItemBrand(rs.getString("item_brand"));
        post.setLocationLat(rs.getDouble("location_lat"));
        post.setLocationLng(rs.getDouble("location_lng"));
        post.setPostStatus(PostStatus.valueOf(rs.getString("post_status")));
        post.setViewCount(rs.getInt("view_count"));
        String kwStr = rs.getString("keywords");
        if (kwStr != null && !kwStr.isBlank()) {
            for (String kw : kwStr.split(",")) post.getKeywords().add(kw.trim());
        }
        return post;
    }
}
