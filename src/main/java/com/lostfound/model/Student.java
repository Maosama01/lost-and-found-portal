package com.lostfound.model;

import com.lostfound.model.enums.UserType;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a student user. Extends the abstract User class.
 * Adds enrollment details and a personal favourites list.
 */
public class Student extends User {

    private String     enrollmentNo;
    private String     department;
    private int        semester;
    private List<Post> favorites;

    /**
     * Constructs a Student with enrollment details.
     * @param userId       database-assigned ID (use 0 for new students)
     * @param username     unique login username
     * @param passwordHash SHA-256 hashed password
     * @param email        student email address
     * @param fullName     student's full name
     * @param enrollmentNo unique enrollment number (e.g., CS2021001)
     * @param department   department name
     * @param semester     current semester (1–8)
     */
    public Student(int userId, String username, String passwordHash,
                   String email, String fullName,
                   String enrollmentNo, String department, int semester) {
        super(userId, username, passwordHash, email, fullName, UserType.STUDENT);
        this.enrollmentNo = enrollmentNo;
        this.department   = department;
        this.semester     = semester;
        this.favorites    = new ArrayList<>();
    }

    /** Adds a post to this student's favourites list (no duplicates). */
    public void addFavorite(Post post) {
        if (!favorites.contains(post)) favorites.add(post);
    }

    /** Removes a post from this student's favourites list. */
    public void removeFavorite(Post post) {
        favorites.remove(post);
    }

    @Override public String getDashboard()      { return "STUDENT_DASHBOARD"; }
    @Override public String getWelcomeMessage() { return "Welcome back, " + getFullName() + "!"; }

    // ── Getters & Setters ─────────────────────────────────────────

    public String     getEnrollmentNo()           { return enrollmentNo; }
    public void       setEnrollmentNo(String e)   { this.enrollmentNo = e; }

    public String     getDepartment()             { return department; }
    public void       setDepartment(String d)     { this.department = d; }

    public int        getSemester()               { return semester; }
    public void       setSemester(int s)          { this.semester = s; }

    public List<Post> getFavorites()              { return favorites; }
}
