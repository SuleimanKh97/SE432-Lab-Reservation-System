package com.campus.labreservation.model;

import java.sql.Timestamp;

/**
 * Abstract base class for all university reservable resources.
 * Concrete subclasses are instantiated via the Factory Method pattern.
 */
public abstract class Resource {

    public static final String TYPE_LABORATORY = "LABORATORY";
    public static final String TYPE_COMPUTER_WORKSTATION = "COMPUTER_WORKSTATION";
    public static final String TYPE_SCIENTIFIC_EQUIPMENT = "SCIENTIFIC_EQUIPMENT";
    public static final String TYPE_MEETING_ROOM = "MEETING_ROOM";

    public static final String STATUS_AVAILABLE = "AVAILABLE";
    public static final String STATUS_UNAVAILABLE = "UNAVAILABLE";
    public static final String STATUS_UNDER_MAINTENANCE = "UNDER_MAINTENANCE";
    public static final String STATUS_INACTIVE = "INACTIVE";

    private int id;
    private String name;
    private String description;
    private String resourceType;
    private String category;
    private String faculty;
    private String department;
    private String location;
    private Integer capacity;
    private String availabilityStatus = STATUS_AVAILABLE;
    private String operatingHours;
    private String imagePath;
    private boolean studentAccessible = true;
    private Integer managedByLabAdminId;
    private Timestamp createdAt;

    /**
     * Returns a concise human-readable summary of type-specific attributes for display.
     */
    public abstract String getSpecificSummary();

    /**
     * Returns combined searchable text representing this resource's specifications,
     * software, hardware, model, facilities, or supported activities.
     */
    public abstract String getSpecsSearchText();

    /**
     * Returns the effective capacity for capacity-based filtering.
     * Subclasses may override to fall back to subtype-specific capacity fields.
     */
    public Integer getEffectiveCapacity() {
        return capacity;
    }

    public String getResourceTypeDisplayName() {
        if (TYPE_LABORATORY.equals(resourceType)) {
            return "Laboratory";
        } else if (TYPE_COMPUTER_WORKSTATION.equals(resourceType)) {
            return "Computer Workstation";
        } else if (TYPE_SCIENTIFIC_EQUIPMENT.equals(resourceType)) {
            return "Scientific Equipment";
        } else if (TYPE_MEETING_ROOM.equals(resourceType)) {
            return "Meeting Room";
        }
        return resourceType != null ? resourceType : "";
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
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

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public String getAvailabilityStatus() {
        return availabilityStatus;
    }

    public void setAvailabilityStatus(String availabilityStatus) {
        this.availabilityStatus = availabilityStatus;
    }

    public String getOperatingHours() {
        return operatingHours;
    }

    public void setOperatingHours(String operatingHours) {
        this.operatingHours = operatingHours;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public boolean isStudentAccessible() {
        return studentAccessible;
    }

    public void setStudentAccessible(boolean studentAccessible) {
        this.studentAccessible = studentAccessible;
    }

    public Integer getManagedByLabAdminId() {
        return managedByLabAdminId;
    }

    public void setManagedByLabAdminId(Integer managedByLabAdminId) {
        this.managedByLabAdminId = managedByLabAdminId;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
