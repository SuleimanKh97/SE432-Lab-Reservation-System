package com.campus.labreservation.strategy;

import com.campus.labreservation.model.Resource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Filters resources by case-insensitive substring match against type-specific specifications
 * ({@link Resource#getSpecsSearchText()}) and resource description.
 */
public class SearchByEquipmentSpecsStrategy implements ResourceSearchStrategy {

    @Override
    public List<Resource> filter(List<Resource> resources, ResourceSearchCriteria criteria) {
        if (resources == null) {
            return new ArrayList<>();
        }
        if (criteria == null || criteria.getEquipmentSpecs() == null
                || criteria.getEquipmentSpecs().trim().isEmpty()) {
            return new ArrayList<>(resources);
        }
        String query = criteria.getEquipmentSpecs().trim().toLowerCase();
        return resources.stream()
                .filter(r -> {
                    if (r == null) {
                        return false;
                    }
                    String specs = r.getSpecsSearchText();
                    String desc = r.getDescription();
                    boolean specsMatch = specs != null && specs.toLowerCase().contains(query);
                    boolean descMatch = desc != null && desc.toLowerCase().contains(query);
                    return specsMatch || descMatch;
                })
                .collect(Collectors.toList());
    }
}
