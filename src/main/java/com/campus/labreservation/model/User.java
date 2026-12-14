package com.campus.labreservation.model;

import java.sql.Timestamp;

/**
 * Represents a system user (Student, Faculty, Lab Admin, or System Admin).
 */
public class User {

    public static final String ROLE_STUDENT = "STUDENT";
    public static final String ROLE_FACULTY = "FACULTY";
    public static final String ROLE_LAB_ADMIN = "LAB_ADMIN";
    public static final String ROLE_SYSTEM_ADMIN = "SYSTEM_ADMIN";

    private int id;
    private String fullName;
    private String email;
    private String passwordHash;
    private String role;
    private String faculty;
    private String department;
    private String universityId;
    private boolean blocked;
    private Timestamp createdAt;

    public User() {
        this.role = ROLE_STUDENT;
        this.blocked = false;
    }

    public User(int id, String fullName, String email, String passwordHash, String role,
                String faculty, String department, String universityId, boolean blocked, Timestamp createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.faculty = faculty;
        this.department = department;
        this.universityId = universityId;
        this.blocked = blocked;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getFaculty() {
        return faculty;
    }

    public void setFaculty(String faculty) {
        this.faculty = faculty;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getUniversityId() {
        return universityId;
    }

    public void setUniversityId(String universityId) {
        this.universityId = universityId;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isStudent() {
        return ROLE_STUDENT.equals(role);
    }

    public boolean isFaculty() {
        return ROLE_FACULTY.equals(role);
    }

    public boolean isLabAdmin() {
        return ROLE_LAB_ADMIN.equals(role);
    }

    public boolean isSystemAdmin() {
        return ROLE_SYSTEM_ADMIN.equals(role);
    }

    public boolean isAdmin() {
        return isLabAdmin() || isSystemAdmin();
    }
}
