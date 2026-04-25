package com.lostfound;

import com.lostfound.exceptions.InvalidLoginException;
import com.lostfound.model.Student;
import com.lostfound.model.User;
import com.lostfound.repository.UserRepository;
import com.lostfound.service.AuthService;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.*;

/**
 * Unit tests for AuthService.
 * Uses a minimal in-memory UserRepository stub — no DB required.
 */
public class AuthServiceTest {

    private AuthService authService;
    private List<User>  inMemoryUsers;

    @Before
    public void setUp() {
        inMemoryUsers = new ArrayList<>();

        // Minimal in-memory UserRepository stub
        UserRepository stubRepo = new UserRepository(null) {
            { items = inMemoryUsers; }

            @Override public void save(User u)             { inMemoryUsers.add(u); }
            @Override public void update(User u)           { inMemoryUsers.removeIf(x -> x.getUserId() == u.getUserId()); inMemoryUsers.add(u); }
            @Override public Optional<User> findById(int id)  { return inMemoryUsers.stream().filter(x -> x.getUserId() == id).findFirst(); }
            @Override public Optional<User> findByUsername(String n) { return inMemoryUsers.stream().filter(x -> x.getUsername().equals(n)).findFirst(); }
            @Override public boolean delete(int id)        { return inMemoryUsers.removeIf(x -> x.getUserId() == id); }
        };

        authService = new AuthService(stubRepo);

        // Pre-register a test student with hashed password
        Student s = new Student(1, "alice", "", "alice@test.com", "Alice", "EN001", "CS", 3);
        s.setPasswordHash(authService.hashPassword("secret123"));
        s.setActive(true);
        inMemoryUsers.add(s);
    }

    @Test
    public void testLoginSuccess() throws InvalidLoginException {
        User user = authService.login("alice", "secret123");
        assertNotNull("User should not be null after login", user);
        assertEquals("alice", user.getUsername());
        assertNotNull("Session token should be set", user.getSessionToken());
    }

    @Test(expected = InvalidLoginException.class)
    public void testLoginWrongPassword() throws InvalidLoginException {
        authService.login("alice", "wrongpassword");
    }

    @Test(expected = InvalidLoginException.class)
    public void testLoginUnknownUser() throws InvalidLoginException {
        authService.login("nobody", "password");
    }

    @Test(expected = InvalidLoginException.class)
    public void testLoginInactiveAccount() throws InvalidLoginException {
        inMemoryUsers.get(0).setActive(false);
        authService.login("alice", "secret123");
    }

    @Test
    public void testHashPasswordConsistency() {
        String h1 = authService.hashPassword("mypassword");
        String h2 = authService.hashPassword("mypassword");
        assertEquals("Same input should always produce same hash", h1, h2);
        assertEquals("SHA-256 hash should be 64 hex characters", 64, h1.length());
    }

    @Test
    public void testHashPasswordUniqueness() {
        String h1 = authService.hashPassword("password1");
        String h2 = authService.hashPassword("password2");
        assertNotEquals("Different passwords should produce different hashes", h1, h2);
    }

    @Test
    public void testSessionVerification() throws InvalidLoginException {
        User loggedIn = authService.login("alice", "secret123");
        User verified = authService.verifySession(loggedIn.getSessionToken());
        assertNotNull("Session should be valid", verified);
        assertEquals("alice", verified.getUsername());
    }

    @Test
    public void testLogout() throws InvalidLoginException {
        User loggedIn = authService.login("alice", "secret123");
        String token = loggedIn.getSessionToken();
        authService.logout(loggedIn.getUserId());
        User verified = authService.verifySession(token);
        assertNull("Session should be invalid after logout", verified);
    }
}
