package com.campus.labreservation.strategy;

import com.campus.labreservation.model.Resource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Filters resources by case-insensitive category match.
 */
public class SearchByCategoryStrategy implements ResourceSearchStrategy {

    @Override
    public List<Resource> filter(List<Resource> resources, ResourceSearchCriteria criteria) {
        if (resources == null) {
            return new ArrayList<>();
        }
        if (criteria == null || criteria.getCategory() == null || criteria.getCategory().trim().isEmpty()) {
            return new ArrayList<>(resources);
        }
        String query = criteria.getCategory().trim().toLowerCase();
        return resources.stream()
                .filter(r -> r != null && r.getCategory() != null
                        && r.getCategory().toLowerCase().contains(query))
                .collect(Collectors.toList());
    }
}
