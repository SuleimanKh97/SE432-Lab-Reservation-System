package com.campus.labreservation.dao;

import com.campus.labreservation.model.MaintenanceSchedule;
import com.campus.labreservation.util.DBConnection;
import com.campus.labreservation.util.ValidationUtil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for managing {@link MaintenanceSchedule} records.
 * All queries strictly use {@link PreparedStatement}.
 */
public class MaintenanceDAO {

    private static final String BASE_SELECT =
            "SELECT m.id, m.resource_id, m.scheduled_by, m.maintenance_date, m.start_time, m.end_time, "
                    + "m.reason, m.status, m.created_at, "
                    + "r.name AS resource_name, u.full_name AS scheduled_by_name "
                    + "FROM maintenance_schedules m "
                    + "INNER JOIN resources r ON m.resource_id = r.id "
                    + "LEFT JOIN users u ON m.scheduled_by = u.id ";

    /**
     * Transactionally creates a new maintenance schedule after validating the time range and fields.
     *
     * @param m maintenance schedule to persist
     * @return generated schedule ID
     * @throws IllegalArgumentException if required fields are missing or {@code endTime <= startTime}
     * @throws SQLException             on database error
     */
    public int createSchedule(MaintenanceSchedule m) throws SQLException {
        if (m == null) {
            throw new IllegalArgumentException("Maintenance schedule must not be null.");
        }
        if (m.getResourceId() <= 0) {
            throw new IllegalArgumentException("Valid resource ID is required.");
        }
        if (m.getMaintenanceDate() == null) {
            throw new IllegalArgumentException("Maintenance date is required.");
        }
        if (!ValidationUtil.isValidTimeRange(m.getStartTime(), m.getEndTime())) {
            throw new IllegalArgumentException("Maintenance end time must be strictly after start time.");
        }
        if (!ValidationUtil.isNotBlank(m.getReason())) {
            throw new IllegalArgumentException("Maintenance reason is required.");
        }

        String status = ValidationUtil.isNotBlank(m.getStatus())
                ? m.getStatus().trim().toUpperCase()
                : MaintenanceSchedule.STATUS_SCHEDULED;
        if (!ValidationUtil.isValidMaintenanceStatus(status)) {
            throw new IllegalArgumentException("Invalid maintenance status: " + status);
        }

        String sql = "INSERT INTO maintenance_schedules "
                + "(resource_id, scheduled_by, maintenance_date, start_time, end_time, reason, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            int generatedId;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, m.getResourceId());
                if (m.getScheduledBy() != null) {
                    ps.setInt(2, m.getScheduledBy());
                } else {
                    ps.setNull(2, Types.INTEGER);
                }
                ps.setDate(3, Date.valueOf(m.getMaintenanceDate()));
                ps.setTime(4, Time.valueOf(m.getStartTime()));
                ps.setTime(5, Time.valueOf(m.getEndTime()));
                ps.setString(6, m.getReason().trim());
                ps.setString(7, status);

                int affected = ps.executeUpdate();
                if (affected == 0) {
                    throw new SQLException("Creating maintenance schedule failed, no rows affected.");
                }
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        generatedId = keys.getInt(1);
                    } else {
                        throw new SQLException("Creating maintenance schedule failed, no generated ID obtained.");
                    }
                }
            }

            conn.commit();
            m.setId(generatedId);
            m.setStatus(status);
            return generatedId;
        } catch (SQLException | RuntimeException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeQuietly(conn);
        }
    }

    public MaintenanceSchedule findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE m.id = ?";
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

    public List<MaintenanceSchedule> findByResourceId(int resourceId) throws SQLException {
        String sql = BASE_SELECT + "WHERE m.resource_id = ? ORDER BY m.maintenance_date DESC, m.start_time DESC, m.id DESC";
        List<MaintenanceSchedule> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, resourceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<MaintenanceSchedule> findAll() throws SQLException {
        String sql = BASE_SELECT + "ORDER BY m.maintenance_date DESC, m.start_time DESC, m.id DESC";
        List<MaintenanceSchedule> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<MaintenanceSchedule> findForLabAdmin(int labAdminId, String department) throws SQLException {
        boolean hasDept = ValidationUtil.isNotBlank(department);
        String sql = hasDept
                ? BASE_SELECT + "WHERE r.managed_by_lab_admin_id = ? OR LOWER(r.department) = LOWER(?) "
                + "ORDER BY m.maintenance_date DESC, m.start_time DESC, m.id DESC"
                : BASE_SELECT + "WHERE r.managed_by_lab_admin_id = ? "
                + "ORDER BY m.maintenance_date DESC, m.start_time DESC, m.id DESC";

        List<MaintenanceSchedule> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, labAdminId);
            if (hasDept) {
                ps.setString(2, department.trim());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public boolean hasMaintenanceConflict(int resourceId, LocalDate date, LocalTime start, LocalTime end)
            throws SQLException {
        if (date == null || !ValidationUtil.isValidTimeRange(start, end)) {
            return false;
        }
        String sql = "SELECT COUNT(*) FROM maintenance_schedules "
                + "WHERE resource_id = ? AND maintenance_date = ? "
                + "AND status IN ('SCHEDULED', 'IN_PROGRESS') "
                + "AND start_time < ? AND end_time > ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, resourceId);
            ps.setDate(2, Date.valueOf(date));
            ps.setTime(3, Time.valueOf(end));
            ps.setTime(4, Time.valueOf(start));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public boolean updateStatus(int id, String status) throws SQLException {
        if (!ValidationUtil.isValidMaintenanceStatus(status)) {
            throw new IllegalArgumentException("Invalid maintenance status: " + status);
        }
        String sql = "UPDATE maintenance_schedules SET status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.trim().toUpperCase());
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteSchedule(int id) throws SQLException {
        String sql = "DELETE FROM maintenance_schedules WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private MaintenanceSchedule mapRow(ResultSet rs) throws SQLException {
        MaintenanceSchedule m = new MaintenanceSchedule();
        m.setId(rs.getInt("id"));
        m.setResourceId(rs.getInt("resource_id"));
        int scheduledBy = rs.getInt("scheduled_by");
        m.setScheduledBy(rs.wasNull() ? null : scheduledBy);
        Date d = rs.getDate("maintenance_date");
        m.setMaintenanceDate(d != null ? d.toLocalDate() : null);
        Time start = rs.getTime("start_time");
        m.setStartTime(start != null ? start.toLocalTime() : null);
        Time end = rs.getTime("end_time");
        m.setEndTime(end != null ? end.toLocalTime() : null);
        m.setReason(rs.getString("reason"));
        m.setStatus(rs.getString("status"));
        m.setCreatedAt(rs.getTimestamp("created_at"));
        m.setResourceName(rs.getString("resource_name"));
        m.setScheduledByName(rs.getString("scheduled_by_name"));
        return m;
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // preserve original exception
            }
        }
    }

    private void closeQuietly(Connection conn) {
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
