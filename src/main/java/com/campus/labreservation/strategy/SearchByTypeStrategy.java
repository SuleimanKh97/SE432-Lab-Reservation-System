package com.campus.labreservation.strategy;

import com.campus.labreservation.model.Resource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Filters resources by exact (case-insensitive) resource type.
 */
public class SearchByTypeStrategy implements ResourceSearchStrategy {

    @Override
    public List<Resource> filter(List<Resource> resources, ResourceSearchCriteria criteria) {
        if (resources == null) {
            return new ArrayList<>();
        }
        if (criteria == null || criteria.getResourceType() == null || criteria.getResourceType().trim().isEmpty()) {
            return new ArrayList<>(resources);
        }
        String targetType = criteria.getResourceType().trim();
        return resources.stream()
                .filter(r -> r != null && r.getResourceType() != null
                        && r.getResourceType().equalsIgnoreCase(targetType))
                .collect(Collectors.toList());
    }
}
