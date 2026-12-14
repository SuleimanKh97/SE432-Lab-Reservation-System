package com.campus.labreservation.dao;

import com.campus.labreservation.model.User;
import com.campus.labreservation.util.DBConnection;
import com.campus.labreservation.util.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for managing {@link User} records.
 * All queries strictly use {@link PreparedStatement} to prevent SQL injection.
 */
public class UserDAO {

    private static final String SELECT_COLUMNS =
            "id, full_name, email, password_hash, role, faculty, department, university_id, blocked, created_at";

    /**
     * Inserts a new user into the database and returns the generated ID.
     *
     * @param user user entity to persist
     * @return generated user ID
     * @throws IllegalArgumentException if required fields are missing or invalid
     * @throws SQLException             if a database error or duplicate constraint violation occurs
     */
    public int createUser(User user) throws SQLException {
        if (user == null) {
            throw new IllegalArgumentException("User must not be null.");
        }
        if (!ValidationUtil.isNotBlank(user.getFullName())) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (!ValidationUtil.isValidEmail(user.getEmail())) {
            throw new IllegalArgumentException("A valid email address is required.");
        }
        if (!ValidationUtil.isNotBlank(user.getPasswordHash())) {
            throw new IllegalArgumentException("Password hash is required.");
        }
        if (!ValidationUtil.isValidUniversityId(user.getUniversityId())) {
            throw new IllegalArgumentException("A valid university ID is required.");
        }
        String role = ValidationUtil.isNotBlank(user.getRole())
                ? user.getRole().trim().toUpperCase()
                : User.ROLE_STUDENT;
        if (!ValidationUtil.isValidRole(role)) {
            throw new IllegalArgumentException("Invalid user role: " + role);
        }

        String sql = "INSERT INTO users (full_name, email, password_hash, role, faculty, department, university_id, blocked) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getFullName().trim());
            ps.setString(2, user.getEmail().trim().toLowerCase());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, role);
            ps.setString(5, trimOrNull(user.getFaculty()));
            ps.setString(6, trimOrNull(user.getDepartment()));
            ps.setString(7, user.getUniversityId().trim());
            ps.setBoolean(8, user.isBlocked());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Creating user failed, no rows affected.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    user.setId(id);
                    user.setRole(role);
                    return id;
                }
                throw new SQLException("Creating user failed, no generated ID obtained.");
            }
        }
    }

    public boolean existsByEmail(String email) throws SQLException {
        if (!ValidationUtil.isNotBlank(email)) {
            return false;
        }
        String sql = "SELECT 1 FROM users WHERE LOWER(email) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existsByEmailExcludingUser(String email, int excludeUserId) throws SQLException {
        if (!ValidationUtil.isNotBlank(email)) {
            return false;
        }
        String sql = "SELECT 1 FROM users WHERE LOWER(email) = LOWER(?) AND id <> ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            ps.setInt(2, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existsByUniversityId(String universityId) throws SQLException {
        if (!ValidationUtil.isNotBlank(universityId)) {
            return false;
        }
        String sql = "SELECT 1 FROM users WHERE LOWER(university_id) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, universityId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existsByUniversityIdExcludingUser(String universityId, int excludeUserId) throws SQLException {
        if (!ValidationUtil.isNotBlank(universityId)) {
            return false;
        }
        String sql = "SELECT 1 FROM users WHERE LOWER(university_id) = LOWER(?) AND id <> ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, universityId.trim());
            ps.setInt(2, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public User findById(int id) throws SQLException {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    public User findByEmail(String email) throws SQLException {
        if (!ValidationUtil.isNotBlank(email)) {
            return null;
        }
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE LOWER(email) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    public List<User> findAll() throws SQLException {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users ORDER BY created_at DESC, id DESC";
        List<User> users = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(mapRow(rs));
            }
        }
        return users;
    }

    public List<User> findByRole(String role) throws SQLException {
        if (!ValidationUtil.isNotBlank(role)) {
            return new ArrayList<>();
        }
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE role = ? ORDER BY full_name ASC, id ASC";
        List<User> users = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(mapRow(rs));
                }
            }
        }
        return users;
    }

    /**
     * Updates a user's own profile fields (full_name, faculty, department, university_id)
     * and optionally updates password_hash if a non-blank hash is present on the User object.
     */
    public boolean updateProfile(User user) throws SQLException {
        if (user == null || user.getId() <= 0) {
            throw new IllegalArgumentException("Valid user with ID is required.");
        }
        if (!ValidationUtil.isNotBlank(user.getFullName())) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (!ValidationUtil.isValidUniversityId(user.getUniversityId())) {
            throw new IllegalArgumentException("A valid university ID is required.");
        }

        boolean updatePassword = ValidationUtil.isNotBlank(user.getPasswordHash());
        String sql = updatePassword
                ? "UPDATE users SET full_name = ?, faculty = ?, department = ?, university_id = ?, password_hash = ? WHERE id = ?"
                : "UPDATE users SET full_name = ?, faculty = ?, department = ?, university_id = ? WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName().trim());
            ps.setString(2, trimOrNull(user.getFaculty()));
            ps.setString(3, trimOrNull(user.getDepartment()));
            ps.setString(4, user.getUniversityId().trim());
            if (updatePassword) {
                ps.setString(5, user.getPasswordHash());
                ps.setInt(6, user.getId());
            } else {
                ps.setInt(5, user.getId());
            }
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Updates user fields manageable by a System Administrator.
     */
    public boolean updateUserByAdmin(User user) throws SQLException {
        if (user == null || user.getId() <= 0) {
            throw new IllegalArgumentException("Valid user with ID is required.");
        }
        if (!ValidationUtil.isNotBlank(user.getFullName())) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (!ValidationUtil.isValidEmail(user.getEmail())) {
            throw new IllegalArgumentException("A valid email address is required.");
        }
        if (!ValidationUtil.isValidUniversityId(user.getUniversityId())) {
            throw new IllegalArgumentException("A valid university ID is required.");
        }
        if (!ValidationUtil.isValidRole(user.getRole())) {
            throw new IllegalArgumentException("Invalid role: " + user.getRole());
        }

        String sql = "UPDATE users SET full_name = ?, email = ?, role = ?, faculty = ?, department = ?, "
                + "university_id = ?, blocked = ? WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName().trim());
            ps.setString(2, user.getEmail().trim().toLowerCase());
            ps.setString(3, user.getRole().trim().toUpperCase());
            ps.setString(4, trimOrNull(user.getFaculty()));
            ps.setString(5, trimOrNull(user.getDepartment()));
            ps.setString(6, user.getUniversityId().trim());
            ps.setBoolean(7, user.isBlocked());
            ps.setInt(8, user.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updatePassword(int userId, String passwordHash) throws SQLException {
        if (!ValidationUtil.isNotBlank(passwordHash)) {
            throw new IllegalArgumentException("Password hash must not be blank.");
        }
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean setBlocked(int userId, boolean blocked) throws SQLException {
        String sql = "UPDATE users SET blocked = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, blocked);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateRole(int userId, String role) throws SQLException {
        if (!ValidationUtil.isValidRole(role)) {
            throw new IllegalArgumentException("Invalid role: " + role);
        }
        String sql = "UPDATE users SET role = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role.trim().toUpperCase());
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteUser(int userId) throws SQLException {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int countBlocked() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users WHERE blocked = 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRole(rs.getString("role"));
        u.setFaculty(rs.getString("faculty"));
        u.setDepartment(rs.getString("department"));
        u.setUniversityId(rs.getString("university_id"));
        u.setBlocked(rs.getBoolean("blocked"));
        u.setCreatedAt(rs.getTimestamp("created_at"));
        return u;
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
