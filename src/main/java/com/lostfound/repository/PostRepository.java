package com.lostfound.repository;

import com.lostfound.dao.PostDAO;
import com.lostfound.model.Post;
import com.lostfound.model.enums.PostType;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Post entities. Delegates persistence to PostDAO.
 * Inherits lambda-based filterBy() and sortBy() from Repository&lt;Post&gt;.
 */
public class PostRepository extends Repository<Post> {

    private final PostDAO postDAO;

    public PostRepository(PostDAO postDAO) {
        this.postDAO = postDAO;
        loadAll();
    }

    private void loadAll() {
        if (postDAO == null) return;
        try { items = postDAO.findAll(); }
        catch (SQLException e) { System.err.println("PostRepository load error: " + e.getMessage()); }
    }

    @Override
    public void save(Post post) {
        try { postDAO.save(post); items.add(post); }
        catch (SQLException e) { throw new RuntimeException("Save post failed", e); }
    }

    @Override
    public void update(Post post) {
        try {
            postDAO.update(post);
            items.removeIf(p -> p.getPostId() == post.getPostId());
            items.add(post);
        } catch (SQLException e) { throw new RuntimeException("Update post failed", e); }
    }

    @Override
    public Optional<Post> findById(int id) {
        return items.stream().filter(p -> p.getPostId() == id).findFirst();
    }

    @Override
    public boolean delete(int id) {
        try {
            boolean deleted = postDAO.delete(id);
            if (deleted) items.removeIf(p -> p.getPostId() == id);
            return deleted;
        } catch (SQLException e) { throw new RuntimeException("Delete post failed", e); }
    }

    /** Returns posts belonging to a specific user. */
    public List<Post> findByUser(int userId) {
        try { return postDAO.findByUser(userId); }
        catch (SQLException e) { throw new RuntimeException("findByUser failed", e); }
    }

    /** Returns posts filtered by category. */
    public List<Post> findByCategory(String category) {
        try { return postDAO.findByCategory(category); }
        catch (SQLException e) { throw new RuntimeException("findByCategory failed", e); }
    }

    /** Returns posts by type (LOST or FOUND) — used by MatchingEngine. */
    public List<Post> findByType(PostType type) {
        try { return postDAO.findByType(type); }
        catch (SQLException e) { throw new RuntimeException("findByType failed", e); }
    }

    /** Performs FULLTEXT keyword search. */
    public List<Post> searchFullText(String keyword) {
        try { return postDAO.searchFullText(keyword); }
        catch (SQLException e) { throw new RuntimeException("searchFullText failed", e); }
    }
}
