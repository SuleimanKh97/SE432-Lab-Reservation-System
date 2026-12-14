package com.campus.labreservation.model;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Represents a scheduled maintenance window for a resource.
 */
public class MaintenanceSchedule {

    public static final String STATUS_SCHEDULED = "SCHEDULED";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    private int id;
    private int resourceId;
    private Integer scheduledBy;
    private LocalDate maintenanceDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String reason;
    private String status;
    private Timestamp createdAt;

    // Joined display fields
    private String resourceName;
    private String scheduledByName;

    public MaintenanceSchedule() {
        this.status = STATUS_SCHEDULED;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getResourceId() {
        return resourceId;
    }

    public void setResourceId(int resourceId) {
        this.resourceId = resourceId;
    }

    public Integer getScheduledBy() {
        return scheduledBy;
    }

    public void setScheduledBy(Integer scheduledBy) {
        this.scheduledBy = scheduledBy;
    }

    public LocalDate getMaintenanceDate() {
        return maintenanceDate;
    }

    public void setMaintenanceDate(LocalDate maintenanceDate) {
        this.maintenanceDate = maintenanceDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public String getResourceName() {
        return resourceName;
    }

    public void setResourceName(String resourceName) {
        this.resourceName = resourceName;
    }

    public String getScheduledByName() {
        return scheduledByName;
    }

    public void setScheduledByName(String scheduledByName) {
        this.scheduledByName = scheduledByName;
    }
}
