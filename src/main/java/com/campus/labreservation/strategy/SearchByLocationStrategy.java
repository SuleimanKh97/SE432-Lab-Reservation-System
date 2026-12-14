package com.campus.labreservation.strategy;

import com.campus.labreservation.model.Resource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Filters resources by case-insensitive partial match on building/room location.
 */
public class SearchByLocationStrategy implements ResourceSearchStrategy {

    @Override
    public List<Resource> filter(List<Resource> resources, ResourceSearchCriteria criteria) {
        if (resources == null) {
            return new ArrayList<>();
        }
        if (criteria == null || criteria.getLocation() == null || criteria.getLocation().trim().isEmpty()) {
            return new ArrayList<>(resources);
        }
        String query = criteria.getLocation().trim().toLowerCase();
        return resources.stream()
                .filter(r -> r != null && r.getLocation() != null && r.getLocation().toLowerCase().contains(query))
                .collect(Collectors.toList());
    }
}
