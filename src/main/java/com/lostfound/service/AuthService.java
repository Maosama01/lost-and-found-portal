package com.lostfound.service;

import com.lostfound.exceptions.DuplicateUserException;
import com.lostfound.exceptions.InvalidLoginException;
import com.lostfound.model.User;
import com.lostfound.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Service layer for authentication, registration, and session management.
 * Passwords are stored as SHA-256 hashes. Sessions use UUID tokens.
 */
public class AuthService {

    private final UserRepository userRepository;
    private final Set<String>    activeSessions;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.activeSessions = new HashSet<>();
    }

    /**
     * Authenticates a user and creates a session token.
     * @param username plaintext username
     * @param password plaintext password
     * @return the authenticated User object
     * @throws InvalidLoginException if credentials are wrong or account is inactive
     */
    public User login(String username, String password) throws InvalidLoginException {
        Optional<User> optUser = userRepository.findByUsername(username);
        if (optUser.isEmpty()) {
            throw new InvalidLoginException("No account found for username: " + username, 2004);
        }
        User user = optUser.get();
        if (!user.isActive()) {
            throw new InvalidLoginException("Account is deactivated: " + username, 2004);
        }
        if (!hashPassword(password).equals(user.getPasswordHash())) {
            throw new InvalidLoginException("Invalid password for user: " + username, 2004);
        }
        String token = UUID.randomUUID().toString();
        user.setSessionToken(token);
        activeSessions.add(token);
        userRepository.update(user);
        return user;
    }

    /**
     * Registers a new user. The password must be set in plaintext before calling;
     * this method hashes it before persisting.
     * @param user the user to register
     * @throws DuplicateUserException if the username already exists
     */
    public void register(User user) throws DuplicateUserException {
        if (userRepository.findByUsername(user.getUsername()).isPresent()) {
            throw new DuplicateUserException("Username already taken: " + user.getUsername());
        }
        user.setPasswordHash(hashPassword(user.getPasswordHash()));
        userRepository.save(user);
    }

    /**
     * Logs out a user by removing their session token.
     * @param userId the ID of the user to log out
     */
    public void logout(int userId) {
        userRepository.findById(userId).ifPresent(u -> {
            activeSessions.remove(u.getSessionToken());
            u.setSessionToken(null);
            userRepository.update(u);
        });
    }

    /**
     * Validates a session token and returns the associated user.
     * @param token the session UUID to check
     * @return the User if the token is valid, otherwise null
     */
    public User verifySession(String token) {
        if (token == null || !activeSessions.contains(token)) return null;
        return userRepository.findAll().stream()
                .filter(u -> token.equals(u.getSessionToken()))
                .findFirst().orElse(null);
    }

    /**
     * Hashes a plaintext password using SHA-256.
     * @param password the plaintext password
     * @return lowercase hex-encoded SHA-256 hash
     */
    public String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
