package com.campus.labreservation.strategy;

import com.campus.labreservation.model.Resource;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Filters resources by date/time slot availability:
 * 1. Resource must be in AVAILABLE status.
 * 2. Requested start/end time must fall within the resource's operating hours (if parseable as HH:mm-HH:mm).
 * 3. Resource ID must not appear in {@link ResourceSearchCriteria#getUnavailableResourceIds()} or predicate
 *    (representing overlapping reservations or scheduled maintenance).
 */
public class SearchByDateTimeStrategy implements ResourceSearchStrategy {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("H:mm");

    @Override
    public List<Resource> filter(List<Resource> resources, ResourceSearchCriteria criteria) {
        if (resources == null) {
            return new ArrayList<>();
        }
        if (criteria == null) {
            return new ArrayList<>(resources);
        }
        boolean hasDateTimeFilter = criteria.getDate() != null
                || criteria.getStartTime() != null
                || criteria.getEndTime() != null
                || criteria.hasUnavailableConstraints();
        if (!hasDateTimeFilter) {
            return new ArrayList<>(resources);
        }

        LocalTime startTime = criteria.getStartTime();
        LocalTime endTime = criteria.getEndTime();
        if (startTime != null && endTime != null && !endTime.isAfter(startTime)) {
            return new ArrayList<>();
        }

        return resources.stream()
                .filter(r -> {
                    if (r == null) {
                        return false;
                    }
                    if (!Resource.STATUS_AVAILABLE.equalsIgnoreCase(r.getAvailabilityStatus())) {
                        return false;
                    }
                    if (criteria.isResourceUnavailable(r.getId())) {
                        return false;
                    }
                    return isWithinOperatingHours(r.getOperatingHours(), startTime, endTime);
                })
                .collect(Collectors.toList());
    }

    /**
     * Checks whether the requested time window falls within an operating hours string formatted as {@code HH:mm-HH:mm}.
     * If operatingHours is null, blank, or not in {@code HH:mm-HH:mm} format, returns {@code true} (unconstrained).
     */
    public static boolean isWithinOperatingHours(String operatingHours, LocalTime startTime, LocalTime endTime) {
        if (operatingHours == null || operatingHours.trim().isEmpty()) {
            return true;
        }
        if (startTime == null && endTime == null) {
            return true;
        }
        String[] parts = operatingHours.trim().split("\\s*-\\s*");
        if (parts.length != 2) {
            return true;
        }
        try {
            LocalTime openTime = LocalTime.parse(parts[0].trim(), TIME_FORMATTER);
            LocalTime closeTime = LocalTime.parse(parts[1].trim(), TIME_FORMATTER);
            if (!closeTime.isAfter(openTime)) {
                return true;
            }
            if (startTime != null && (startTime.isBefore(openTime) || !startTime.isBefore(closeTime))) {
                return false;
            }
            if (endTime != null && (endTime.isAfter(closeTime) || !endTime.isAfter(openTime))) {
                return false;
            }
            return true;
        } catch (DateTimeParseException e) {
            return true;
        }
    }
}
