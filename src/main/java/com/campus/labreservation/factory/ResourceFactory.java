package com.campus.labreservation.factory;

import com.campus.labreservation.model.Resource;

import java.util.Map;

/**
 * Abstract Creator in the Factory Method pattern for creating concrete {@link Resource} objects.
 */
public abstract class ResourceFactory {

    /**
     * Factory method implemented by concrete factories to instantiate and populate
     * a specific {@link Resource} subclass.
     *
     * @param params parameter map containing common and type-specific attributes
     * @return concrete {@link Resource} instance
     */
    public abstract Resource createResource(Map<String, String> params);

    /**
     * Populates attributes shared by all resource types.
     */
    protected void populateCommonFields(Resource r, Map<String, String> params) {
        if (r == null || params == null) {
            return;
        }
        Integer id = parseIntOrNull(params, "id");
        if (id != null) {
            r.setId(id);
        }
        r.setName(getTrimmed(params, "name"));
        r.setDescription(getTrimmed(params, "description"));
        r.setCategory(getTrimmed(params, "category"));
        r.setFaculty(getTrimmed(params, "faculty"));
        r.setDepartment(getTrimmed(params, "department"));
        r.setLocation(getTrimmed(params, "location"));
        r.setCapacity(parseIntOrNull(params, "capacity"));

        String status = getTrimmed(params, "availabilityStatus");
        if (status != null && !status.isEmpty()) {
            r.setAvailabilityStatus(status.toUpperCase());
        } else {
            r.setAvailabilityStatus(Resource.STATUS_AVAILABLE);
        }

        r.setOperatingHours(getTrimmed(params, "operatingHours"));
        r.setImagePath(getTrimmed(params, "imagePath"));

        if (params.containsKey("studentAccessible")) {
            String val = getTrimmed(params, "studentAccessible");
            boolean accessible = "true".equalsIgnoreCase(val)
                    || "1".equals(val)
                    || "on".equalsIgnoreCase(val)
                    || "yes".equalsIgnoreCase(val);
            r.setStudentAccessible(accessible);
        } else {
            r.setStudentAccessible(true);
        }

        r.setManagedByLabAdminId(parseIntOrNull(params, "managedByLabAdminId"));
    }

    protected String getTrimmed(Map<String, String> params, String key) {
        if (params == null || key == null) {
            return null;
        }
        String value = params.get(key);
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    protected Integer parseIntOrNull(Map<String, String> params, String key) {
        String value = getTrimmed(params, key);
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Resolves the concrete {@link ResourceFactory} for the given resource type constant.
     *
     * @param resourceType one of {@link Resource#TYPE_LABORATORY}, {@link Resource#TYPE_COMPUTER_WORKSTATION},
     *                     {@link Resource#TYPE_SCIENTIFIC_EQUIPMENT}, {@link Resource#TYPE_MEETING_ROOM}
     * @return matching concrete factory
     * @throws IllegalArgumentException if resourceType is null or unsupported
     */
    public static ResourceFactory getFactory(String resourceType) {
        if (resourceType == null || resourceType.trim().isEmpty()) {
            throw new IllegalArgumentException("Resource type must not be null or empty.");
        }
        String normalized = resourceType.trim().toUpperCase();
        switch (normalized) {
            case Resource.TYPE_LABORATORY:
                return new LaboratoryFactory();
            case Resource.TYPE_COMPUTER_WORKSTATION:
                return new ComputerWorkstationFactory();
            case Resource.TYPE_SCIENTIFIC_EQUIPMENT:
                return new ScientificEquipmentFactory();
            case Resource.TYPE_MEETING_ROOM:
                return new MeetingRoomFactory();
            default:
                throw new IllegalArgumentException("Unsupported resource type: " + resourceType);
        }
    }

    /**
     * Convenience method combining {@link #getFactory(String)} and {@link #createResource(Map)}.
     */
    public static Resource create(String resourceType, Map<String, String> params) {
        return getFactory(resourceType).createResource(params);
    }
}
