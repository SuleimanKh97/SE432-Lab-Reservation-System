package com.campus.labreservation.dao;

import com.campus.labreservation.factory.ResourceFactory;
import com.campus.labreservation.model.ComputerWorkstationResource;
import com.campus.labreservation.model.LaboratoryResource;
import com.campus.labreservation.model.MeetingRoomResource;
import com.campus.labreservation.model.Reservation;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.ScientificEquipmentResource;
import com.campus.labreservation.util.DBConnection;
import com.campus.labreservation.util.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for managing {@link Resource} entities and their subtype tables
 * (laboratories, computer_workstations, scientific_equipment, meeting_rooms).
 * Reconstructs concrete subclasses via {@link ResourceFactory}.
 */
public class ResourceDAO {

    private static final String BASE_SELECT =
            "SELECT r.id, r.name, r.description, r.resource_type, r.category, r.faculty, r.department, "
                    + "r.location, r.capacity, r.availability_status, r.operating_hours, r.image_path, "
                    + "r.student_accessible, r.managed_by_lab_admin_id, r.created_at, "
                    + "l.lab_number, l.lab_supervisor, l.available_workstations, l.supported_activities, "
                    + "cw.computer_specs, cw.installed_software, cw.operating_system, "
                    + "se.equipment_model, se.serial_number, se.usage_instructions, se.required_training, "
                    + "mr.room_number, mr.seating_capacity, mr.available_facilities "
                    + "FROM resources r "
                    + "LEFT JOIN laboratories l ON r.id = l.resource_id "
                    + "LEFT JOIN computer_workstations cw ON r.id = cw.resource_id "
                    + "LEFT JOIN scientific_equipment se ON r.id = se.resource_id "
                    + "LEFT JOIN meeting_rooms mr ON r.id = mr.resource_id ";

    /**
     * Transactionally inserts a resource into {@code resources} and its matching subtype table.
     *
     * @param resource concrete {@link Resource} subclass
     * @return generated resource ID
     * @throws SQLException on database error (transaction is rolled back)
     */
    public int createResource(Resource resource) throws SQLException {
        validateResourceForWrite(resource);

        String resourceType = resource.getResourceType().trim().toUpperCase();
        String status = ValidationUtil.isNotBlank(resource.getAvailabilityStatus())
                ? resource.getAvailabilityStatus().trim().toUpperCase()
                : Resource.STATUS_AVAILABLE;
        if (!ValidationUtil.isValidResourceStatus(status)) {
            throw new IllegalArgumentException("Invalid availability status: " + status);
        }

        String insertBaseSql = "INSERT INTO resources "
                + "(name, description, resource_type, category, faculty, department, location, capacity, "
                + "availability_status, operating_hours, image_path, student_accessible, managed_by_lab_admin_id) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            int generatedId;
            try (PreparedStatement ps = conn.prepareStatement(insertBaseSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, resource.getName().trim());
                ps.setString(2, trimOrNull(resource.getDescription()));
                ps.setString(3, resourceType);
                ps.setString(4, trimOrNull(resource.getCategory()));
                ps.setString(5, trimOrNull(resource.getFaculty()));
                ps.setString(6, trimOrNull(resource.getDepartment()));
                ps.setString(7, trimOrNull(resource.getLocation()));
                setNullableInt(ps, 8, resource.getCapacity());
                ps.setString(9, status);
                ps.setString(10, ValidationUtil.isNotBlank(resource.getOperatingHours())
                        ? resource.getOperatingHours().trim()
                        : "08:00-20:00");
                ps.setString(11, trimOrNull(resource.getImagePath()));
                ps.setBoolean(12, resource.isStudentAccessible());
                setNullableInt(ps, 13, resource.getManagedByLabAdminId());

                int affected = ps.executeUpdate();
                if (affected == 0) {
                    throw new SQLException("Creating resource failed, no rows affected.");
                }
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        generatedId = keys.getInt(1);
                    } else {
                        throw new SQLException("Creating resource failed, no generated ID obtained.");
                    }
                }
            }

            resource.setId(generatedId);
            resource.setResourceType(resourceType);
            resource.setAvailabilityStatus(status);

            insertSubtypeRow(conn, resource);

            conn.commit();
            return generatedId;
        } catch (SQLException | RuntimeException e) {
            resource.setId(0);
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * Transactionally updates a resource in {@code resources} and its matching subtype table.
     * If the resource type changed, cleans up the previous subtype table row within the same transaction.
     */
    public boolean updateResource(Resource resource) throws SQLException {
        if (resource == null || resource.getId() <= 0) {
            throw new IllegalArgumentException("Valid resource with ID is required.");
        }
        validateResourceForWrite(resource);

        String newType = resource.getResourceType().trim().toUpperCase();
        String status = ValidationUtil.isNotBlank(resource.getAvailabilityStatus())
                ? resource.getAvailabilityStatus().trim().toUpperCase()
                : Resource.STATUS_AVAILABLE;
        if (!ValidationUtil.isValidResourceStatus(status)) {
            throw new IllegalArgumentException("Invalid availability status: " + status);
        }

        String selectOldTypeSql = "SELECT resource_type FROM resources WHERE id = ? FOR UPDATE";
        String updateBaseSql = "UPDATE resources SET name = ?, description = ?, resource_type = ?, category = ?, "
                + "faculty = ?, department = ?, location = ?, capacity = ?, availability_status = ?, "
                + "operating_hours = ?, image_path = ?, student_accessible = ?, managed_by_lab_admin_id = ? "
                + "WHERE id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String oldType;
            try (PreparedStatement ps = conn.prepareStatement(selectOldTypeSql)) {
                ps.setInt(1, resource.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    oldType = rs.getString("resource_type");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(updateBaseSql)) {
                ps.setString(1, resource.getName().trim());
                ps.setString(2, trimOrNull(resource.getDescription()));
                ps.setString(3, newType);
                ps.setString(4, trimOrNull(resource.getCategory()));
                ps.setString(5, trimOrNull(resource.getFaculty()));
                ps.setString(6, trimOrNull(resource.getDepartment()));
                ps.setString(7, trimOrNull(resource.getLocation()));
                setNullableInt(ps, 8, resource.getCapacity());
                ps.setString(9, status);
                ps.setString(10, ValidationUtil.isNotBlank(resource.getOperatingHours())
                        ? resource.getOperatingHours().trim()
                        : "08:00-20:00");
                ps.setString(11, trimOrNull(resource.getImagePath()));
                ps.setBoolean(12, resource.isStudentAccessible());
                setNullableInt(ps, 13, resource.getManagedByLabAdminId());
                ps.setInt(14, resource.getId());
                ps.executeUpdate();
            }

            if (oldType != null && !oldType.equalsIgnoreCase(newType)) {
                deleteSubtypeRow(conn, resource.getId(), oldType);
                insertSubtypeRow(conn, resource);
            } else {
                int subtypeUpdated = updateSubtypeRow(conn, resource);
                if (subtypeUpdated == 0) {
                    insertSubtypeRow(conn, resource);
                }
            }

            conn.commit();
            return true;
        } catch (SQLException | RuntimeException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            closeQuietly(conn);
        }
    }

    public boolean deleteResource(int id) throws SQLException {
        String sql = "DELETE FROM resources WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public Resource findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE r.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowViaFactory(rs);
                }
                return null;
            }
        }
    }

    public List<Resource> findAll() throws SQLException {
        String sql = BASE_SELECT + "ORDER BY r.name ASC, r.id ASC";
        List<Resource> resources = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                resources.add(mapRowViaFactory(rs));
            }
        }
        return resources;
    }

    public List<Resource> findByLabAdminOrDepartment(int labAdminId, String department) throws SQLException {
        boolean hasDept = ValidationUtil.isNotBlank(department);
        String sql = hasDept
                ? BASE_SELECT + "WHERE r.managed_by_lab_admin_id = ? OR LOWER(r.department) = LOWER(?) ORDER BY r.name ASC, r.id ASC"
                : BASE_SELECT + "WHERE r.managed_by_lab_admin_id = ? ORDER BY r.name ASC, r.id ASC";

        List<Resource> resources = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, labAdminId);
            if (hasDept) {
                ps.setString(2, department.trim());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resources.add(mapRowViaFactory(rs));
                }
            }
        }
        return resources;
    }

    public boolean updateAvailabilityStatus(int id, String status) throws SQLException {
        if (!ValidationUtil.isValidResourceStatus(status)) {
            throw new IllegalArgumentException("Invalid availability status: " + status);
        }
        String sql = "UPDATE resources SET availability_status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.trim().toUpperCase());
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Computes utilization statistics for a single resource.
     * Returned map keys: {@code totalReservations}, {@code approvedCount}, {@code completedCount},
     * {@code pendingCount}, {@code rejectedCount}, {@code cancelledCount}, {@code totalApprovedHours}.
     */
    public Map<String, Object> getResourceUtilizationStats(int resourceId) throws SQLException {
        Map<String, Object> stats = createEmptyStatsMap();
        String sql = "SELECT status, start_time, end_time FROM reservations WHERE resource_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, resourceId);
            try (ResultSet rs = ps.executeQuery()) {
                double totalHours = 0.0;
                while (rs.next()) {
                    totalHours = accumulateStatRow(stats, rs.getString("status"),
                            rs.getTime("start_time"), rs.getTime("end_time"), totalHours);
                }
                stats.put("totalApprovedHours", roundToTwoDecimals(totalHours));
            }
        }
        return stats;
    }

    /**
     * Computes utilization statistics keyed by resource ID for all resources in the system.
     */
    public Map<Integer, Map<String, Object>> getAllResourceUtilizationStats() throws SQLException {
        Map<Integer, Map<String, Object>> result = new LinkedHashMap<>();
        Map<Integer, Double> hoursByResource = new HashMap<>();

        String initSql = "SELECT id FROM resources ORDER BY id ASC";
        String resSql = "SELECT resource_id, status, start_time, end_time FROM reservations";

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(initSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int rid = rs.getInt("id");
                    result.put(rid, createEmptyStatsMap());
                    hoursByResource.put(rid, 0.0);
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(resSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int rid = rs.getInt("resource_id");
                    Map<String, Object> stats = result.computeIfAbsent(rid, k -> createEmptyStatsMap());
                    double prevHours = hoursByResource.getOrDefault(rid, 0.0);
                    double updatedHours = accumulateStatRow(stats, rs.getString("status"),
                            rs.getTime("start_time"), rs.getTime("end_time"), prevHours);
                    hoursByResource.put(rid, updatedHours);
                }
            }
        }

        for (Map.Entry<Integer, Map<String, Object>> entry : result.entrySet()) {
            double h = hoursByResource.getOrDefault(entry.getKey(), 0.0);
            entry.getValue().put("totalApprovedHours", roundToTwoDecimals(h));
        }
        return result;
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM resources";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Map<String, Object> createEmptyStatsMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("totalReservations", 0);
        map.put("approvedCount", 0);
        map.put("completedCount", 0);
        map.put("pendingCount", 0);
        map.put("rejectedCount", 0);
        map.put("cancelledCount", 0);
        map.put("totalApprovedHours", 0.0);
        return map;
    }

    private double accumulateStatRow(Map<String, Object> stats, String status,
                                     Time startSqlTime, Time endSqlTime, double currentHours) {
        stats.put("totalReservations", ((Integer) stats.get("totalReservations")) + 1);
        if (Reservation.STATUS_APPROVED.equalsIgnoreCase(status)) {
            stats.put("approvedCount", ((Integer) stats.get("approvedCount")) + 1);
            currentHours += computeDurationHours(startSqlTime, endSqlTime);
        } else if (Reservation.STATUS_COMPLETED.equalsIgnoreCase(status)) {
            stats.put("completedCount", ((Integer) stats.get("completedCount")) + 1);
            currentHours += computeDurationHours(startSqlTime, endSqlTime);
        } else if (Reservation.STATUS_PENDING_APPROVAL.equalsIgnoreCase(status)) {
            stats.put("pendingCount", ((Integer) stats.get("pendingCount")) + 1);
        } else if (Reservation.STATUS_REJECTED.equalsIgnoreCase(status)) {
            stats.put("rejectedCount", ((Integer) stats.get("rejectedCount")) + 1);
        } else if (Reservation.STATUS_CANCELLED.equalsIgnoreCase(status)) {
            stats.put("cancelledCount", ((Integer) stats.get("cancelledCount")) + 1);
        }
        return currentHours;
    }

    private double computeDurationHours(Time startSqlTime, Time endSqlTime) {
        if (startSqlTime == null || endSqlTime == null) {
            return 0.0;
        }
        LocalTime start = startSqlTime.toLocalTime();
        LocalTime end = endSqlTime.toLocalTime();
        if (!end.isAfter(start)) {
            return 0.0;
        }
        long minutes = Duration.between(start, end).toMinutes();
        return minutes / 60.0;
    }

    private double roundToTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private Resource mapRowViaFactory(ResultSet rs) throws SQLException {
        String resourceType = rs.getString("resource_type");
        Map<String, String> params = new HashMap<>();

        params.put("id", String.valueOf(rs.getInt("id")));
        params.put("name", rs.getString("name"));
        params.put("description", rs.getString("description"));
        params.put("category", rs.getString("category"));
        params.put("faculty", rs.getString("faculty"));
        params.put("department", rs.getString("department"));
        params.put("location", rs.getString("location"));
        Integer capacity = getNullableInt(rs, "capacity");
        if (capacity != null) {
            params.put("capacity", String.valueOf(capacity));
        }
        params.put("availabilityStatus", rs.getString("availability_status"));
        params.put("operatingHours", rs.getString("operating_hours"));
        params.put("imagePath", rs.getString("image_path"));
        params.put("studentAccessible", String.valueOf(rs.getBoolean("student_accessible")));
        Integer managedBy = getNullableInt(rs, "managed_by_lab_admin_id");
        if (managedBy != null) {
            params.put("managedByLabAdminId", String.valueOf(managedBy));
        }

        // Laboratory fields
        params.put("labNumber", rs.getString("lab_number"));
        params.put("labSupervisor", rs.getString("lab_supervisor"));
        Integer availWorkstations = getNullableInt(rs, "available_workstations");
        if (availWorkstations != null) {
            params.put("availableWorkstations", String.valueOf(availWorkstations));
        }
        params.put("supportedActivities", rs.getString("supported_activities"));

        // Computer Workstation fields
        params.put("computerSpecs", rs.getString("computer_specs"));
        params.put("installedSoftware", rs.getString("installed_software"));
        params.put("operatingSystem", rs.getString("operating_system"));

        // Scientific Equipment fields
        params.put("equipmentModel", rs.getString("equipment_model"));
        params.put("serialNumber", rs.getString("serial_number"));
        params.put("usageInstructions", rs.getString("usage_instructions"));
        params.put("requiredTraining", rs.getString("required_training"));

        // Meeting Room fields
        params.put("roomNumber", rs.getString("room_number"));
        Integer seatingCapacity = getNullableInt(rs, "seating_capacity");
        if (seatingCapacity != null) {
            params.put("seatingCapacity", String.valueOf(seatingCapacity));
        }
        params.put("availableFacilities", rs.getString("available_facilities"));

        Resource resource = ResourceFactory.getFactory(resourceType).createResource(params);
        resource.setCreatedAt(rs.getTimestamp("created_at"));
        return resource;
    }

    private void insertSubtypeRow(Connection conn, Resource resource) throws SQLException {
        if (resource instanceof LaboratoryResource) {
            LaboratoryResource lab = (LaboratoryResource) resource;
            String sql = "INSERT INTO laboratories (resource_id, lab_number, lab_supervisor, available_workstations, supported_activities) "
                    + "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, lab.getId());
                ps.setString(2, trimOrNull(lab.getLabNumber()));
                ps.setString(3, trimOrNull(lab.getLabSupervisor()));
                setNullableInt(ps, 4, lab.getAvailableWorkstations());
                ps.setString(5, trimOrNull(lab.getSupportedActivities()));
                ps.executeUpdate();
            }
        } else if (resource instanceof ComputerWorkstationResource) {
            ComputerWorkstationResource cw = (ComputerWorkstationResource) resource;
            String sql = "INSERT INTO computer_workstations (resource_id, computer_specs, installed_software, operating_system) "
                    + "VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, cw.getId());
                ps.setString(2, trimOrNull(cw.getComputerSpecs()));
                ps.setString(3, trimOrNull(cw.getInstalledSoftware()));
                ps.setString(4, trimOrNull(cw.getOperatingSystem()));
                ps.executeUpdate();
            }
        } else if (resource instanceof ScientificEquipmentResource) {
            ScientificEquipmentResource eq = (ScientificEquipmentResource) resource;
            String sql = "INSERT INTO scientific_equipment (resource_id, equipment_model, serial_number, usage_instructions, required_training) "
                    + "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, eq.getId());
                ps.setString(2, trimOrNull(eq.getEquipmentModel()));
                ps.setString(3, trimOrNull(eq.getSerialNumber()));
                ps.setString(4, trimOrNull(eq.getUsageInstructions()));
                ps.setString(5, trimOrNull(eq.getRequiredTraining()));
                ps.executeUpdate();
            }
        } else if (resource instanceof MeetingRoomResource) {
            MeetingRoomResource room = (MeetingRoomResource) resource;
            String sql = "INSERT INTO meeting_rooms (resource_id, room_number, seating_capacity, available_facilities) "
                    + "VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, room.getId());
                ps.setString(2, trimOrNull(room.getRoomNumber()));
                setNullableInt(ps, 3, room.getSeatingCapacity());
                ps.setString(4, trimOrNull(room.getAvailableFacilities()));
                ps.executeUpdate();
            }
        } else {
            throw new IllegalArgumentException("Unsupported Resource subclass: " + resource.getClass().getName());
        }
    }

    private int updateSubtypeRow(Connection conn, Resource resource) throws SQLException {
        if (resource instanceof LaboratoryResource) {
            LaboratoryResource lab = (LaboratoryResource) resource;
            String sql = "UPDATE laboratories SET lab_number = ?, lab_supervisor = ?, available_workstations = ?, "
                    + "supported_activities = ? WHERE resource_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, trimOrNull(lab.getLabNumber()));
                ps.setString(2, trimOrNull(lab.getLabSupervisor()));
                setNullableInt(ps, 3, lab.getAvailableWorkstations());
                ps.setString(4, trimOrNull(lab.getSupportedActivities()));
                ps.setInt(5, lab.getId());
                return ps.executeUpdate();
            }
        } else if (resource instanceof ComputerWorkstationResource) {
            ComputerWorkstationResource cw = (ComputerWorkstationResource) resource;
            String sql = "UPDATE computer_workstations SET computer_specs = ?, installed_software = ?, "
                    + "operating_system = ? WHERE resource_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, trimOrNull(cw.getComputerSpecs()));
                ps.setString(2, trimOrNull(cw.getInstalledSoftware()));
                ps.setString(3, trimOrNull(cw.getOperatingSystem()));
                ps.setInt(4, cw.getId());
                return ps.executeUpdate();
            }
        } else if (resource instanceof ScientificEquipmentResource) {
            ScientificEquipmentResource eq = (ScientificEquipmentResource) resource;
            String sql = "UPDATE scientific_equipment SET equipment_model = ?, serial_number = ?, "
                    + "usage_instructions = ?, required_training = ? WHERE resource_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, trimOrNull(eq.getEquipmentModel()));
                ps.setString(2, trimOrNull(eq.getSerialNumber()));
                ps.setString(3, trimOrNull(eq.getUsageInstructions()));
                ps.setString(4, trimOrNull(eq.getRequiredTraining()));
                ps.setInt(5, eq.getId());
                return ps.executeUpdate();
            }
        } else if (resource instanceof MeetingRoomResource) {
            MeetingRoomResource room = (MeetingRoomResource) resource;
            String sql = "UPDATE meeting_rooms SET room_number = ?, seating_capacity = ?, "
                    + "available_facilities = ? WHERE resource_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, trimOrNull(room.getRoomNumber()));
                setNullableInt(ps, 2, room.getSeatingCapacity());
                ps.setString(3, trimOrNull(room.getAvailableFacilities()));
                ps.setInt(4, room.getId());
                return ps.executeUpdate();
            }
        } else {
            throw new IllegalArgumentException("Unsupported Resource subclass: " + resource.getClass().getName());
        }
    }

    private void deleteSubtypeRow(Connection conn, int resourceId, String oldType) throws SQLException {
        String table;
        String normalized = oldType.trim().toUpperCase();
        switch (normalized) {
            case Resource.TYPE_LABORATORY:
                table = "laboratories";
                break;
            case Resource.TYPE_COMPUTER_WORKSTATION:
                table = "computer_workstations";
                break;
            case Resource.TYPE_SCIENTIFIC_EQUIPMENT:
                table = "scientific_equipment";
                break;
            case Resource.TYPE_MEETING_ROOM:
                table = "meeting_rooms";
                break;
            default:
                return;
        }
        String sql = "DELETE FROM " + table + " WHERE resource_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, resourceId);
            ps.executeUpdate();
        }
    }

    private void validateResourceForWrite(Resource resource) {
        if (resource == null) {
            throw new IllegalArgumentException("Resource must not be null.");
        }
        if (!ValidationUtil.isNotBlank(resource.getName())) {
            throw new IllegalArgumentException("Resource name is required.");
        }
        if (!ValidationUtil.isValidResourceType(resource.getResourceType())) {
            throw new IllegalArgumentException("Invalid resource type: " + resource.getResourceType());
        }
        if (resource.getCapacity() != null && resource.getCapacity() < 0) {
            throw new IllegalArgumentException("Resource capacity must be non-negative.");
        }
    }

    private void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value != null) {
            ps.setInt(index, value);
        } else {
            ps.setNull(index, Types.INTEGER);
        }
    }

    private Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int val = rs.getInt(column);
        return rs.wasNull() ? null : val;
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // Preserve original exception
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
