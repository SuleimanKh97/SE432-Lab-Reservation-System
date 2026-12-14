package com.campus.labreservation.strategy;

import com.campus.labreservation.model.Resource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Filters resources by availability status (AVAILABLE, UNAVAILABLE, UNDER_MAINTENANCE, INACTIVE).
 */
public class SearchByAvailabilityStrategy implements ResourceSearchStrategy {

    @Override
    public List<Resource> filter(List<Resource> resources, ResourceSearchCriteria criteria) {
        if (resources == null) {
            return new ArrayList<>();
        }
        if (criteria == null || criteria.getAvailabilityStatus() == null
                || criteria.getAvailabilityStatus().trim().isEmpty()) {
            return new ArrayList<>(resources);
        }
        String targetStatus = criteria.getAvailabilityStatus().trim();
        return resources.stream()
                .filter(r -> r != null && r.getAvailabilityStatus() != null
                        && r.getAvailabilityStatus().equalsIgnoreCase(targetStatus))
                .collect(Collectors.toList());
    }
}
