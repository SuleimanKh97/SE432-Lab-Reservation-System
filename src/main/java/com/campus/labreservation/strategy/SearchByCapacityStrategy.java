package com.campus.labreservation.strategy;

import com.campus.labreservation.model.Resource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Filters resources whose effective capacity (capacity, seating capacity, or available workstations)
 * is at least {@link ResourceSearchCriteria#getMinCapacity()}.
 */
public class SearchByCapacityStrategy implements ResourceSearchStrategy {

    @Override
    public List<Resource> filter(List<Resource> resources, ResourceSearchCriteria criteria) {
        if (resources == null) {
            return new ArrayList<>();
        }
        if (criteria == null || criteria.getMinCapacity() == null || criteria.getMinCapacity() <= 0) {
            return new ArrayList<>(resources);
        }
        int minCapacity = criteria.getMinCapacity();
        return resources.stream()
                .filter(r -> {
                    if (r == null) {
                        return false;
                    }
                    Integer effective = r.getEffectiveCapacity();
                    return effective != null && effective >= minCapacity;
                })
                .collect(Collectors.toList());
    }
}
