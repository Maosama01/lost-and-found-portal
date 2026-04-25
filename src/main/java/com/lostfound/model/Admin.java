package com.lostfound.model;

import com.lostfound.model.enums.UserType;

/**
 * Represents an administrator user. Extends the abstract User class.
 * Admins have access to moderation features and the admin dashboard.
 */
public class Admin extends User {

    private String adminCode;

    /**
     * Constructs an Admin user.
     * @param userId       database-assigned ID (use 0 for new admins)
     * @param username     unique login username
     * @param passwordHash SHA-256 hashed password
     * @param email        admin email address
     * @param fullName     admin's full name
     * @param adminCode    unique admin access code (e.g., ADMIN001)
     */
    public Admin(int userId, String username, String passwordHash,
                 String email, String fullName, String adminCode) {
        super(userId, username, passwordHash, email, fullName, UserType.ADMIN);
        this.adminCode = adminCode;
    }

    @Override public String getDashboard()      { return "ADMIN_DASHBOARD"; }
    @Override public String getWelcomeMessage() { return "Admin Panel — Welcome, " + getFullName(); }

    public String getAdminCode()            { return adminCode; }
    public void   setAdminCode(String code) { this.adminCode = code; }
}
