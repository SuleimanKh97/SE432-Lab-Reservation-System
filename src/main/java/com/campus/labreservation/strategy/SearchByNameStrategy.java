package com.campus.labreservation.strategy;

import com.campus.labreservation.model.Resource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Filters resources by case-insensitive partial match on resource name.
 */
public class SearchByNameStrategy implements ResourceSearchStrategy {

    @Override
    public List<Resource> filter(List<Resource> resources, ResourceSearchCriteria criteria) {
        if (resources == null) {
            return new ArrayList<>();
        }
        if (criteria == null || criteria.getName() == null || criteria.getName().trim().isEmpty()) {
            return new ArrayList<>(resources);
        }
        String query = criteria.getName().trim().toLowerCase();
        return resources.stream()
                .filter(r -> r != null && r.getName() != null && r.getName().toLowerCase().contains(query))
                .collect(Collectors.toList());
    }
}
