package com.campus.labreservation.strategy;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Encapsulates multi-criteria search parameters passed to {@link ResourceSearchStrategy} implementations.
 */
public class ResourceSearchCriteria {

    private String name;
    private String resourceType;
    private String faculty;
    private String department;
    private String location;
    private String availabilityStatus;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer minCapacity;
    private String equipmentSpecs;
    private String category;
    private String userRole;
    private Set<Integer> unavailableResourceIds = new HashSet<>();
    private Predicate<Integer> unavailableResourcePredicate;

    public ResourceSearchCriteria() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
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

    public String getAvailabilityStatus() {
        return availabilityStatus;
    }

    public void setAvailabilityStatus(String availabilityStatus) {
        this.availabilityStatus = availabilityStatus;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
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

    public Integer getMinCapacity() {
        return minCapacity;
    }

    public void setMinCapacity(Integer minCapacity) {
        this.minCapacity = minCapacity;
    }

    public String getEquipmentSpecs() {
        return equipmentSpecs;
    }

    public void setEquipmentSpecs(String equipmentSpecs) {
        this.equipmentSpecs = equipmentSpecs;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getUserRole() {
        return userRole;
    }

    public void setUserRole(String userRole) {
        this.userRole = userRole;
    }

    public Set<Integer> getUnavailableResourceIds() {
        return unavailableResourceIds == null
                ? Collections.emptySet()
                : Collections.unmodifiableSet(unavailableResourceIds);
    }

    public void setUnavailableResourceIds(Set<Integer> unavailableResourceIds) {
        if (unavailableResourceIds == null) {
            this.unavailableResourceIds = new HashSet<>();
        } else {
            this.unavailableResourceIds = new HashSet<>(unavailableResourceIds);
        }
    }

    public Predicate<Integer> getUnavailableResourcePredicate() {
        return unavailableResourcePredicate;
    }

    public void setUnavailableResourcePredicate(Predicate<Integer> unavailableResourcePredicate) {
        this.unavailableResourcePredicate = unavailableResourcePredicate;
    }

    public boolean isResourceUnavailable(int resourceId) {
        if (unavailableResourceIds != null && unavailableResourceIds.contains(resourceId)) {
            return true;
        }
        return unavailableResourcePredicate != null && unavailableResourcePredicate.test(resourceId);
    }

    public boolean hasUnavailableConstraints() {
        return (unavailableResourceIds != null && !unavailableResourceIds.isEmpty())
                || unavailableResourcePredicate != null;
    }
}
