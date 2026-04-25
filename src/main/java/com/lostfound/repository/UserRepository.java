package com.lostfound.repository;

import com.lostfound.dao.UserDAO;
import com.lostfound.model.User;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Repository for User entities. Delegates persistence to UserDAO.
 * Inherits lambda-based filterBy() and sortBy() from Repository&lt;User&gt;.
 */
public class UserRepository extends Repository<User> {

    private final UserDAO userDAO;

    public UserRepository(UserDAO userDAO) {
        this.userDAO = userDAO;
        loadAll();
    }

    /** Loads all users from the database into the in-memory cache. */
    private void loadAll() {
        if (userDAO == null) return;
        try { items = userDAO.findAll(); }
        catch (SQLException e) { System.err.println("UserRepository load error: " + e.getMessage()); }
    }

    @Override
    public void save(User user) {
        try { userDAO.save(user); items.add(user); }
        catch (SQLException e) { throw new RuntimeException("Save user failed", e); }
    }

    @Override
    public void update(User user) {
        try {
            userDAO.update(user);
            items.removeIf(u -> u.getUserId() == user.getUserId());
            items.add(user);
        } catch (SQLException e) { throw new RuntimeException("Update user failed", e); }
    }

    @Override
    public Optional<User> findById(int id) {
        return items.stream().filter(u -> u.getUserId() == id).findFirst();
    }

    /**
     * Finds a user by their unique username.
     * @param username the login username
     * @return Optional containing the user if found
     */
    public Optional<User> findByUsername(String username) {
        Optional<User> cached = items.stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username))
                .findFirst();
        if (cached.isPresent()) return cached;
        try { return userDAO.findByUsername(username); }
        catch (SQLException e) { throw new RuntimeException("findByUsername failed", e); }
    }

    @Override
    public boolean delete(int id) {
        try {
            boolean deleted = userDAO.delete(id);
            if (deleted) items.removeIf(u -> u.getUserId() == id);
            return deleted;
        } catch (SQLException e) { throw new RuntimeException("Delete user failed", e); }
    }
}
