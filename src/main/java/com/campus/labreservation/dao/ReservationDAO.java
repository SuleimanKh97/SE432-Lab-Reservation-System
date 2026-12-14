package com.campus.labreservation.dao;

import com.campus.labreservation.model.Reservation;
import com.campus.labreservation.model.ReservationApprovalHistory;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.strategy.SearchByDateTimeStrategy;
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
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Data Access Object for {@link Reservation} and {@link ReservationApprovalHistory} records.
 * Enforces double-booking prevention and transactional integrity using BOTH:
 * <ul>
 *     <li>An in-JVM per-resource lock guard ({@link ConcurrentHashMap}) for concurrent threads</li>
 *     <li>Database row-level locking ({@code SELECT ... FROM resources WHERE id = ? FOR UPDATE})
 *         inside {@code setAutoCommit(false)} transactions for multi-connection safety</li>
 * </ul>
 */
public class ReservationDAO {

    private static final ConcurrentHashMap<Integer, Object> RESOURCE_LOCKS = new ConcurrentHashMap<>();

    private static final String BASE_SELECT =
            "SELECT res.id, res.user_id, res.resource_id, res.reservation_date, res.start_time, res.end_time, "
                    + "res.purpose, res.status, res.rejection_reason, res.approved_by, res.created_at, res.updated_at, "
                    + "u.full_name AS user_name, u.email AS user_email, u.role AS user_role, "
                    + "r.name AS resource_name, r.resource_type, r.location AS resource_location, "
                    + "r.faculty, r.department "
                    + "FROM reservations res "
                    + "INNER JOIN users u ON res.user_id = u.id "
                    + "INNER JOIN resources r ON res.resource_id = r.id ";

    private static Object getResourceLock(int resourceId) {
        return RESOURCE_LOCKS.computeIfAbsent(resourceId, k -> new Object());
    }

    /**
     * Atomically validates and creates a new reservation in {@code PENDING_APPROVAL} status,
     * recording the initial entry in {@code reservation_approval_history}.
     *
     * @param r reservation request details
     * @return generated reservation ID
     * @throws IllegalArgumentException if input parameters are invalid or resource does not exist
     * @throws IllegalStateException    if resource is unavailable, outside operating hours, or conflicts
     *                                  with scheduled maintenance or an existing active reservation
     * @throws SQLException             on database error
     */
    public int createReservationAtomic(Reservation r) throws SQLException {
        if (r == null) {
            throw new IllegalArgumentException("Reservation must not be null.");
        }
        if (r.getUserId() <= 0) {
            throw new IllegalArgumentException("Valid user ID is required.");
        }
        if (r.getResourceId() <= 0) {
            throw new IllegalArgumentException("Valid resource ID is required.");
        }
        if (r.getReservationDate() == null) {
            throw new IllegalArgumentException("Reservation date is required.");
        }
        if (!ValidationUtil.isValidTimeRange(r.getStartTime(), r.getEndTime())) {
            throw new IllegalArgumentException("End time must be strictly after start time.");
        }
        if (!ValidationUtil.isNotBlank(r.getPurpose())) {
            throw new IllegalArgumentException("Reservation purpose is required.");
        }

        synchronized (getResourceLock(r.getResourceId())) {
            Connection conn = null;
            try {
                conn = DBConnection.getConnection();
                conn.setAutoCommit(false);

                // 1. Acquire DB row-level lock on the target resource
                String lockSql = "SELECT id, availability_status, operating_hours FROM resources WHERE id = ? FOR UPDATE";
                String availabilityStatus;
                String operatingHours;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, r.getResourceId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Resource not found: " + r.getResourceId());
                        }
                        availabilityStatus = rs.getString("availability_status");
                        operatingHours = rs.getString("operating_hours");
                    }
                }

                // 2. Verify resource is AVAILABLE
                if (!Resource.STATUS_AVAILABLE.equalsIgnoreCase(availabilityStatus)) {
                    throw new IllegalStateException(
                            "Resource is not currently available for booking (status: " + availabilityStatus + ").");
                }

                // 3. Verify requested slot falls within operating hours (if parseable HH:mm-HH:mm)
                if (!SearchByDateTimeStrategy.isWithinOperatingHours(operatingHours, r.getStartTime(), r.getEndTime())) {
                    throw new IllegalStateException(
                            "Requested time slot falls outside resource operating hours (" + operatingHours + ").");
                }

                Date sqlDate = Date.valueOf(r.getReservationDate());
                Time sqlStart = Time.valueOf(r.getStartTime());
                Time sqlEnd = Time.valueOf(r.getEndTime());

                // 4. Check maintenance_schedules for overlap
                if (hasMaintenanceOverlap(conn, r.getResourceId(), sqlDate, sqlStart, sqlEnd)) {
                    throw new IllegalStateException(
                            "Resource is scheduled for maintenance during the requested time slot.");
                }

                // 5. Check active reservations (PENDING_APPROVAL or APPROVED) for overlap
                String overlapSql = "SELECT COUNT(*) FROM reservations "
                        + "WHERE resource_id = ? AND reservation_date = ? "
                        + "AND status IN ('PENDING_APPROVAL', 'APPROVED') "
                        + "AND start_time < ? AND end_time > ?";
                try (PreparedStatement ps = conn.prepareStatement(overlapSql)) {
                    ps.setInt(1, r.getResourceId());
                    ps.setDate(2, sqlDate);
                    ps.setTime(3, sqlEnd);
                    ps.setTime(4, sqlStart);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new IllegalStateException("Time slot overlaps with an existing reservation.");
                        }
                    }
                }

                // 6. Insert reservation with status PENDING_APPROVAL
                String insertResSql = "INSERT INTO reservations "
                        + "(user_id, resource_id, reservation_date, start_time, end_time, purpose, status, rejection_reason, approved_by) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, NULL, NULL)";
                int generatedId;
                try (PreparedStatement ps = conn.prepareStatement(insertResSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, r.getUserId());
                    ps.setInt(2, r.getResourceId());
                    ps.setDate(3, sqlDate);
                    ps.setTime(4, sqlStart);
                    ps.setTime(5, sqlEnd);
                    ps.setString(6, r.getPurpose().trim());
                    ps.setString(7, Reservation.STATUS_PENDING_APPROVAL);

                    int affected = ps.executeUpdate();
                    if (affected == 0) {
                        throw new SQLException("Creating reservation failed, no rows affected.");
                    }
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            generatedId = keys.getInt(1);
                        } else {
                            throw new SQLException("Creating reservation failed, no generated ID obtained.");
                        }
                    }
                }

                // 7. Record initial approval history audit entry
                insertApprovalHistory(conn, generatedId, r.getUserId(), null,
                        Reservation.STATUS_PENDING_APPROVAL, "Reservation submitted");

                conn.commit();
                r.setId(generatedId);
                r.setStatus(Reservation.STATUS_PENDING_APPROVAL);
                return generatedId;
            } catch (SQLException | RuntimeException e) {
                rollbackQuietly(conn);
                throw e;
            } finally {
                closeQuietly(conn);
            }
        }
    }

    /**
     * Atomically approves a {@code PENDING_APPROVAL} reservation after acquiring both the in-JVM
     * resource lock and DB row-level lock and re-verifying there are no conflicting approved
     * reservations or active maintenance schedules.
     *
     * @throws IllegalArgumentException if reservation does not exist
     * @throws IllegalStateException    if reservation is not pending or conflicts with approved booking/maintenance
     * @throws SQLException             on database error
     */
    public boolean approveReservationAtomic(int reservationId, int adminId, String notes) throws SQLException {
        Integer resourceId = findResourceIdForReservation(reservationId);
        if (resourceId == null) {
            throw new IllegalArgumentException("Reservation not found: " + reservationId);
        }

        synchronized (getResourceLock(resourceId)) {
            Connection conn = null;
            try {
                conn = DBConnection.getConnection();
                conn.setAutoCommit(false);

                // 1. Lock the resource row first (consistent lock ordering with createReservationAtomic)
                String lockResourceSql = "SELECT id FROM resources WHERE id = ? FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(lockResourceSql)) {
                    ps.setInt(1, resourceId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Resource not found for reservation: " + reservationId);
                        }
                    }
                }

                // 2. Re-read reservation inside transaction
                String selectResSql = "SELECT resource_id, reservation_date, start_time, end_time, status "
                        + "FROM reservations WHERE id = ? FOR UPDATE";
                Date sqlDate;
                Time sqlStart;
                Time sqlEnd;
                String currentStatus;
                try (PreparedStatement ps = conn.prepareStatement(selectResSql)) {
                    ps.setInt(1, reservationId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Reservation not found: " + reservationId);
                        }
                        sqlDate = rs.getDate("reservation_date");
                        sqlStart = rs.getTime("start_time");
                        sqlEnd = rs.getTime("end_time");
                        currentStatus = rs.getString("status");
                    }
                }

                if (!Reservation.STATUS_PENDING_APPROVAL.equalsIgnoreCase(currentStatus)) {
                    throw new IllegalStateException(
                            "Only PENDING_APPROVAL reservations can be approved (current status: " + currentStatus + ").");
                }

                // 3. Re-check no OTHER APPROVED reservation overlaps
                String overlapSql = "SELECT COUNT(*) FROM reservations "
                        + "WHERE id <> ? AND resource_id = ? AND reservation_date = ? "
                        + "AND status = 'APPROVED' AND start_time < ? AND end_time > ?";
                try (PreparedStatement ps = conn.prepareStatement(overlapSql)) {
                    ps.setInt(1, reservationId);
                    ps.setInt(2, resourceId);
                    ps.setDate(3, sqlDate);
                    ps.setTime(4, sqlEnd);
                    ps.setTime(5, sqlStart);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new IllegalStateException(
                                    "Cannot approve: another approved reservation overlaps this time slot.");
                        }
                    }
                }

                // 4. Re-check no scheduled/in-progress maintenance overlaps
                if (hasMaintenanceOverlap(conn, resourceId, sqlDate, sqlStart, sqlEnd)) {
                    throw new IllegalStateException(
                            "Cannot approve: resource is scheduled for maintenance during this time slot.");
                }

                // 5. Update reservation to APPROVED
                String updateSql = "UPDATE reservations SET status = ?, approved_by = ?, rejection_reason = NULL WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, Reservation.STATUS_APPROVED);
                    ps.setInt(2, adminId);
                    ps.setInt(3, reservationId);
                    ps.executeUpdate();
                }

                // 6. Insert approval history entry
                String effectiveNotes = ValidationUtil.isNotBlank(notes) ? notes.trim() : "Reservation approved";
                insertApprovalHistory(conn, reservationId, adminId, currentStatus,
                        Reservation.STATUS_APPROVED, effectiveNotes);

                conn.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                rollbackQuietly(conn);
                throw e;
            } finally {
                closeQuietly(conn);
            }
        }
    }

    /**
     * Transactionally rejects a {@code PENDING_APPROVAL} reservation with a mandatory reason
     * and records an entry in {@code reservation_approval_history}.
     */
    public boolean rejectReservation(int reservationId, int adminId, String reason) throws SQLException {
        if (!ValidationUtil.isNotBlank(reason)) {
            throw new IllegalArgumentException("Rejection reason is required.");
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String selectSql = "SELECT status FROM reservations WHERE id = ? FOR UPDATE";
            String currentStatus;
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setInt(1, reservationId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Reservation not found: " + reservationId);
                    }
                    currentStatus = rs.getString("status");
                }
            }

            if (!Reservation.STATUS_PENDING_APPROVAL.equalsIgnoreCase(currentStatus)) {
                throw new IllegalStateException(
                        "Only PENDING_APPROVAL reservations can be rejected (current status: " + currentStatus + ").");
            }

            String trimmedReason = reason.trim();
            String updateSql = "UPDATE reservations SET status = ?, rejection_reason = ?, approved_by = ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, Reservation.STATUS_REJECTED);
                ps.setString(2, trimmedReason);
                ps.setInt(3, adminId);
                ps.setInt(4, reservationId);
                ps.executeUpdate();
            }

            insertApprovalHistory(conn, reservationId, adminId, currentStatus,
                    Reservation.STATUS_REJECTED, trimmedReason);

            conn.commit();
            return true;
        } catch (SQLException | RuntimeException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * Transactionally cancels a {@code PENDING_APPROVAL} or {@code APPROVED} reservation.
     * Non-admin users may only cancel their own reservations before the scheduled start date/time.
     * Cancelling immediately frees the time slot for new reservations.
     *
     * @throws IllegalArgumentException if reservation does not exist
     * @throws SecurityException        if a non-admin attempts to cancel another user's reservation
     * @throws IllegalStateException    if status is not cancellable or start time has already passed (non-admin)
     */
    public boolean cancelReservation(int reservationId, int actorId, boolean isAdmin) throws SQLException {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String selectSql = "SELECT user_id, reservation_date, start_time, status "
                    + "FROM reservations WHERE id = ? FOR UPDATE";
            int ownerId;
            LocalDate reservationDate;
            LocalTime startTime;
            String currentStatus;
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setInt(1, reservationId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Reservation not found: " + reservationId);
                    }
                    ownerId = rs.getInt("user_id");
                    Date d = rs.getDate("reservation_date");
                    Time t = rs.getTime("start_time");
                    reservationDate = d != null ? d.toLocalDate() : null;
                    startTime = t != null ? t.toLocalTime() : null;
                    currentStatus = rs.getString("status");
                }
            }

            boolean cancellableStatus = Reservation.STATUS_PENDING_APPROVAL.equalsIgnoreCase(currentStatus)
                    || Reservation.STATUS_APPROVED.equalsIgnoreCase(currentStatus);
            if (!cancellableStatus) {
                throw new IllegalStateException(
                        "Only PENDING_APPROVAL or APPROVED reservations can be cancelled (current status: "
                                + currentStatus + ").");
            }

            if (!isAdmin) {
                if (ownerId != actorId) {
                    throw new SecurityException("You are not authorized to cancel another user's reservation.");
                }
                if (reservationDate != null && startTime != null) {
                    LocalDateTime slotStart = LocalDateTime.of(reservationDate, startTime);
                    if (!slotStart.isAfter(LocalDateTime.now())) {
                        throw new IllegalStateException(
                                "Reservations can only be cancelled before their scheduled start time.");
                    }
                }
            }

            String updateSql = "UPDATE reservations SET status = ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, Reservation.STATUS_CANCELLED);
                ps.setInt(2, reservationId);
                ps.executeUpdate();
            }

            String note = isAdmin ? "Cancelled by administrator" : "Cancelled by user";
            insertApprovalHistory(conn, reservationId, actorId, currentStatus,
                    Reservation.STATUS_CANCELLED, note);

            conn.commit();
            return true;
        } catch (SQLException | RuntimeException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * Transactionally transitions an {@code APPROVED} reservation to {@code COMPLETED}
     * and logs the change in {@code reservation_approval_history}.
     */
    public boolean completeReservation(int reservationId, int adminId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String selectSql = "SELECT status FROM reservations WHERE id = ? FOR UPDATE";
            String currentStatus;
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setInt(1, reservationId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Reservation not found: " + reservationId);
                    }
                    currentStatus = rs.getString("status");
                }
            }

            if (!Reservation.STATUS_APPROVED.equalsIgnoreCase(currentStatus)) {
                throw new IllegalStateException(
                        "Only APPROVED reservations can be marked as COMPLETED (current status: " + currentStatus + ").");
            }

            String updateSql = "UPDATE reservations SET status = ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, Reservation.STATUS_COMPLETED);
                ps.setInt(2, reservationId);
                ps.executeUpdate();
            }

            insertApprovalHistory(conn, reservationId, adminId, currentStatus,
                    Reservation.STATUS_COMPLETED, "Reservation marked as completed");

            conn.commit();
            return true;
        } catch (SQLException | RuntimeException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeQuietly(conn);
        }
    }

    public Reservation findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE res.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapReservationRow(rs);
                }
                return null;
            }
        }
    }

    public List<Reservation> findByUserId(int userId) throws SQLException {
        String sql = BASE_SELECT + "WHERE res.user_id = ? ORDER BY res.reservation_date DESC, res.start_time DESC, res.id DESC";
        List<Reservation> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReservationRow(rs));
                }
            }
        }
        return list;
    }

    public List<Reservation> findByResourceId(int resourceId) throws SQLException {
        String sql = BASE_SELECT + "WHERE res.resource_id = ? ORDER BY res.reservation_date DESC, res.start_time DESC, res.id DESC";
        List<Reservation> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, resourceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReservationRow(rs));
                }
            }
        }
        return list;
    }

    public List<Reservation> findAll() throws SQLException {
        String sql = BASE_SELECT + "ORDER BY res.reservation_date DESC, res.start_time DESC, res.id DESC";
        List<Reservation> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapReservationRow(rs));
            }
        }
        return list;
    }

    public List<Reservation> findForLabAdmin(int labAdminId, String department) throws SQLException {
        boolean hasDept = ValidationUtil.isNotBlank(department);
        String sql = hasDept
                ? BASE_SELECT + "WHERE r.managed_by_lab_admin_id = ? OR LOWER(r.department) = LOWER(?) "
                + "ORDER BY res.reservation_date DESC, res.start_time DESC, res.id DESC"
                : BASE_SELECT + "WHERE r.managed_by_lab_admin_id = ? "
                + "ORDER BY res.reservation_date DESC, res.start_time DESC, res.id DESC";

        List<Reservation> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, labAdminId);
            if (hasDept) {
                ps.setString(2, department.trim());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReservationRow(rs));
                }
            }
        }
        return list;
    }

    public List<ReservationApprovalHistory> findApprovalHistory(int reservationId) throws SQLException {
        String sql = "SELECT h.id, h.reservation_id, h.action_by, h.previous_status, h.new_status, h.notes, h.action_at, "
                + "u.full_name AS action_by_name "
                + "FROM reservation_approval_history h "
                + "LEFT JOIN users u ON h.action_by = u.id "
                + "WHERE h.reservation_id = ? "
                + "ORDER BY h.action_at ASC, h.id ASC";
        List<ReservationApprovalHistory> history = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReservationApprovalHistory entry = new ReservationApprovalHistory();
                    entry.setId(rs.getInt("id"));
                    entry.setReservationId(rs.getInt("reservation_id"));
                    entry.setActionBy(getNullableInt(rs, "action_by"));
                    entry.setPreviousStatus(rs.getString("previous_status"));
                    entry.setNewStatus(rs.getString("new_status"));
                    entry.setNotes(rs.getString("notes"));
                    entry.setActionAt(rs.getTimestamp("action_at"));
                    entry.setActionByName(rs.getString("action_by_name"));
                    history.add(entry);
                }
            }
        }
        return history;
    }

    /**
     * Returns the set of resource IDs that have either an overlapping active reservation
     * ({@code PENDING_APPROVAL} or {@code APPROVED}) OR an overlapping active maintenance schedule
     * ({@code SCHEDULED} or {@code IN_PROGRESS}) for the given date and time slot.
     * Used by {@link SearchByDateTimeStrategy}.
     */
    public Set<Integer> findUnavailableResourceIdsForSlot(LocalDate date, LocalTime start, LocalTime end)
            throws SQLException {
        Set<Integer> unavailable = new HashSet<>();
        if (date == null || !ValidationUtil.isValidTimeRange(start, end)) {
            return unavailable;
        }

        Date sqlDate = Date.valueOf(date);
        Time sqlStart = Time.valueOf(start);
        Time sqlEnd = Time.valueOf(end);

        String resSql = "SELECT DISTINCT resource_id FROM reservations "
                + "WHERE reservation_date = ? AND status IN ('PENDING_APPROVAL', 'APPROVED') "
                + "AND start_time < ? AND end_time > ?";
        String maintSql = "SELECT DISTINCT resource_id FROM maintenance_schedules "
                + "WHERE maintenance_date = ? AND status IN ('SCHEDULED', 'IN_PROGRESS') "
                + "AND start_time < ? AND end_time > ?";

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(resSql)) {
                ps.setDate(1, sqlDate);
                ps.setTime(2, sqlEnd);
                ps.setTime(3, sqlStart);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        unavailable.add(rs.getInt("resource_id"));
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(maintSql)) {
                ps.setDate(1, sqlDate);
                ps.setTime(2, sqlEnd);
                ps.setTime(3, sqlStart);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        unavailable.add(rs.getInt("resource_id"));
                    }
                }
            }
        }
        return unavailable;
    }

    /**
     * Returns reservation counts grouped by status for dashboards.
     * When {@code labAdminId == null} and {@code department} is blank, aggregates across all resources.
     * Returned keys: {@code total}, {@code PENDING_APPROVAL}, {@code APPROVED}, {@code REJECTED},
     * {@code CANCELLED}, {@code COMPLETED}.
     */
    public Map<String, Integer> getReservationSummaryStats(Integer labAdminId, String department) throws SQLException {
        Map<String, Integer> stats = new LinkedHashMap<>();
        stats.put("total", 0);
        stats.put(Reservation.STATUS_PENDING_APPROVAL, 0);
        stats.put(Reservation.STATUS_APPROVED, 0);
        stats.put(Reservation.STATUS_REJECTED, 0);
        stats.put(Reservation.STATUS_CANCELLED, 0);
        stats.put(Reservation.STATUS_COMPLETED, 0);

        boolean hasAdmin = labAdminId != null;
        boolean hasDept = ValidationUtil.isNotBlank(department);

        String sql;
        if (hasAdmin && hasDept) {
            sql = "SELECT res.status, COUNT(*) AS cnt FROM reservations res "
                    + "INNER JOIN resources r ON res.resource_id = r.id "
                    + "WHERE r.managed_by_lab_admin_id = ? OR LOWER(r.department) = LOWER(?) "
                    + "GROUP BY res.status";
        } else if (hasAdmin) {
            sql = "SELECT res.status, COUNT(*) AS cnt FROM reservations res "
                    + "INNER JOIN resources r ON res.resource_id = r.id "
                    + "WHERE r.managed_by_lab_admin_id = ? "
                    + "GROUP BY res.status";
        } else if (hasDept) {
            sql = "SELECT res.status, COUNT(*) AS cnt FROM reservations res "
                    + "INNER JOIN resources r ON res.resource_id = r.id "
                    + "WHERE LOWER(r.department) = LOWER(?) "
                    + "GROUP BY res.status";
        } else {
            sql = "SELECT status, COUNT(*) AS cnt FROM reservations GROUP BY status";
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            if (hasAdmin) {
                ps.setInt(idx++, labAdminId);
            }
            if (hasDept) {
                ps.setString(idx, department.trim());
            }
            int total = 0;
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String st = rs.getString("status");
                    int cnt = rs.getInt("cnt");
                    stats.put(st, cnt);
                    total += cnt;
                }
            }
            stats.put("total", total);
        }
        return stats;
    }

    private Integer findResourceIdForReservation(int reservationId) throws SQLException {
        String sql = "SELECT resource_id FROM reservations WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("resource_id") : null;
            }
        }
    }

    private boolean hasMaintenanceOverlap(Connection conn, int resourceId, Date date, Time start, Time end)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_schedules "
                + "WHERE resource_id = ? AND maintenance_date = ? "
                + "AND status IN ('SCHEDULED', 'IN_PROGRESS') "
                + "AND start_time < ? AND end_time > ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, resourceId);
            ps.setDate(2, date);
            ps.setTime(3, end);
            ps.setTime(4, start);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private void insertApprovalHistory(Connection conn, int reservationId, Integer actionBy,
                                       String previousStatus, String newStatus, String notes) throws SQLException {
        String sql = "INSERT INTO reservation_approval_history "
                + "(reservation_id, action_by, previous_status, new_status, notes) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            if (actionBy != null) {
                ps.setInt(2, actionBy);
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            if (previousStatus != null) {
                ps.setString(3, previousStatus);
            } else {
                ps.setNull(3, Types.VARCHAR);
            }
            ps.setString(4, newStatus);
            if (notes != null) {
                ps.setString(5, notes);
            } else {
                ps.setNull(5, Types.VARCHAR);
            }
            ps.executeUpdate();
        }
    }

    private Reservation mapReservationRow(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setId(rs.getInt("id"));
        r.setUserId(rs.getInt("user_id"));
        r.setResourceId(rs.getInt("resource_id"));
        Date d = rs.getDate("reservation_date");
        r.setReservationDate(d != null ? d.toLocalDate() : null);
        Time start = rs.getTime("start_time");
        r.setStartTime(start != null ? start.toLocalTime() : null);
        Time end = rs.getTime("end_time");
        r.setEndTime(end != null ? end.toLocalTime() : null);
        r.setPurpose(rs.getString("purpose"));
        r.setStatus(rs.getString("status"));
        r.setRejectionReason(rs.getString("rejection_reason"));
        r.setApprovedBy(getNullableInt(rs, "approved_by"));
        r.setCreatedAt(rs.getTimestamp("created_at"));
        r.setUpdatedAt(rs.getTimestamp("updated_at"));

        r.setUserName(rs.getString("user_name"));
        r.setUserEmail(rs.getString("user_email"));
        r.setUserRole(rs.getString("user_role"));
        r.setResourceName(rs.getString("resource_name"));
        r.setResourceType(rs.getString("resource_type"));
        r.setResourceLocation(rs.getString("resource_location"));
        r.setFaculty(rs.getString("faculty"));
        r.setDepartment(rs.getString("department"));
        return r;
    }

    private Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int val = rs.getInt(column);
        return rs.wasNull() ? null : val;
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
