package com.campus.labreservation.dao;

import com.campus.labreservation.model.Department;
import com.campus.labreservation.model.Faculty;
import com.campus.labreservation.model.ResourceCategory;
import com.campus.labreservation.model.SystemSetting;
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
 * Data Access Object for system administration configuration tables:
 * {@code faculties}, {@code departments}, {@code resource_categories}, and {@code system_settings}.
 */
public class AdminConfigDAO {

    // -------------------------------------------------------------------------
    // Faculties
    // -------------------------------------------------------------------------

    public List<Faculty> findAllFaculties() throws SQLException {
        String sql = "SELECT id, name FROM faculties ORDER BY name ASC, id ASC";
        List<Faculty> faculties = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                faculties.add(new Faculty(rs.getInt("id"), rs.getString("name")));
            }
        }
        return faculties;
    }

    public int addFaculty(String name) throws SQLException {
        if (!ValidationUtil.isNotBlank(name)) {
            throw new IllegalArgumentException("Faculty name is required.");
        }
        String sql = "INSERT INTO faculties (name) VALUES (?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name.trim());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Adding faculty failed, no rows affected.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("Adding faculty failed, no generated ID obtained.");
            }
        }
    }

    public boolean deleteFaculty(int id) throws SQLException {
        String sql = "DELETE FROM faculties WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    // -------------------------------------------------------------------------
    // Departments
    // -------------------------------------------------------------------------

    public List<Department> findAllDepartments() throws SQLException {
        String sql = "SELECT d.id, d.faculty_id, d.name, f.name AS faculty_name "
                + "FROM departments d "
                + "INNER JOIN faculties f ON d.faculty_id = f.id "
                + "ORDER BY f.name ASC, d.name ASC, d.id ASC";
        List<Department> departments = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                departments.add(new Department(
                        rs.getInt("id"),
                        rs.getInt("faculty_id"),
                        rs.getString("name"),
                        rs.getString("faculty_name")));
            }
        }
        return departments;
    }

    public List<Department> findDepartmentsByFaculty(int facultyId) throws SQLException {
        String sql = "SELECT d.id, d.faculty_id, d.name, f.name AS faculty_name "
                + "FROM departments d "
                + "INNER JOIN faculties f ON d.faculty_id = f.id "
                + "WHERE d.faculty_id = ? "
                + "ORDER BY d.name ASC, d.id ASC";
        List<Department> departments = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facultyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    departments.add(new Department(
                            rs.getInt("id"),
                            rs.getInt("faculty_id"),
                            rs.getString("name"),
                            rs.getString("faculty_name")));
                }
            }
        }
        return departments;
    }

    public int addDepartment(int facultyId, String name) throws SQLException {
        if (facultyId <= 0) {
            throw new IllegalArgumentException("Valid faculty ID is required.");
        }
        if (!ValidationUtil.isNotBlank(name)) {
            throw new IllegalArgumentException("Department name is required.");
        }
        String sql = "INSERT INTO departments (faculty_id, name) VALUES (?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, facultyId);
            ps.setString(2, name.trim());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Adding department failed, no rows affected.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("Adding department failed, no generated ID obtained.");
            }
        }
    }

    public boolean deleteDepartment(int id) throws SQLException {
        String sql = "DELETE FROM departments WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    // -------------------------------------------------------------------------
    // Resource Categories
    // -------------------------------------------------------------------------

    public List<ResourceCategory> findAllCategories() throws SQLException {
        String sql = "SELECT id, name, description FROM resource_categories ORDER BY name ASC, id ASC";
        List<ResourceCategory> categories = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(new ResourceCategory(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("description")));
            }
        }
        return categories;
    }

    public int addCategory(String name, String description) throws SQLException {
        if (!ValidationUtil.isNotBlank(name)) {
            throw new IllegalArgumentException("Category name is required.");
        }
        String sql = "INSERT INTO resource_categories (name, description) VALUES (?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name.trim());
            ps.setString(2, trimOrNull(description));
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Adding category failed, no rows affected.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("Adding category failed, no generated ID obtained.");
            }
        }
    }

    public boolean deleteCategory(int id) throws SQLException {
        String sql = "DELETE FROM resource_categories WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    // -------------------------------------------------------------------------
    // System Settings
    // -------------------------------------------------------------------------

    public List<SystemSetting> findAllSettings() throws SQLException {
        String sql = "SELECT setting_key, setting_value, description FROM system_settings ORDER BY setting_key ASC";
        List<SystemSetting> settings = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                settings.add(new SystemSetting(
                        rs.getString("setting_key"),
                        rs.getString("setting_value"),
                        rs.getString("description")));
            }
        }
        return settings;
    }

    public String getSetting(String key, String defaultVal) throws SQLException {
        if (!ValidationUtil.isNotBlank(key)) {
            return defaultVal;
        }
        String sql = "SELECT setting_value FROM system_settings WHERE setting_key = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String val = rs.getString("setting_value");
                    return val != null ? val : defaultVal;
                }
                return defaultVal;
            }
        }
    }

    /**
     * Inserts or updates a system setting transactionally (portable ANSI SQL across MySQL and H2).
     * When {@code description} is null on an update, preserves the existing description.
     */
    public void upsertSetting(String key, String value, String description) throws SQLException {
        if (!ValidationUtil.isNotBlank(key)) {
            throw new IllegalArgumentException("Setting key is required.");
        }
        if (value == null) {
            throw new IllegalArgumentException("Setting value must not be null.");
        }

        String trimmedKey = key.trim();
        String trimmedVal = value.trim();
        String trimmedDesc = trimOrNull(description);

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            int updated;
            if (trimmedDesc != null) {
                String updateSql = "UPDATE system_settings SET setting_value = ?, description = ? WHERE setting_key = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, trimmedVal);
                    ps.setString(2, trimmedDesc);
                    ps.setString(3, trimmedKey);
                    updated = ps.executeUpdate();
                }
            } else {
                String updateSql = "UPDATE system_settings SET setting_value = ? WHERE setting_key = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, trimmedVal);
                    ps.setString(2, trimmedKey);
                    updated = ps.executeUpdate();
                }
            }

            if (updated == 0) {
                String insertSql = "INSERT INTO system_settings (setting_key, setting_value, description) VALUES (?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setString(1, trimmedKey);
                    ps.setString(2, trimmedVal);
                    ps.setString(3, trimmedDesc);
                    ps.executeUpdate();
                }
            }

            conn.commit();
        } catch (SQLException | RuntimeException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                    // preserve original exception
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                    // ignore
                }
                try {
                    conn.close();
                } catch (SQLException ignored) {
                    // ignore
                }
            }
        }
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
