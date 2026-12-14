package com.campus.labreservation.strategy;

import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Context class in the Strategy pattern supporting both single-strategy and multi-criteria
 * chained resource search, while enforcing Student role authorization boundaries.
 */
public class ResourceSearchContext {

    private final List<ResourceSearchStrategy> strategies = new ArrayList<>();

    public ResourceSearchContext() {
    }

    public ResourceSearchContext(ResourceSearchStrategy strategy) {
        setStrategy(strategy);
    }

    /**
     * Replaces all configured strategies with a single strategy.
     */
    public void setStrategy(ResourceSearchStrategy strategy) {
        strategies.clear();
        if (strategy != null) {
            strategies.add(strategy);
        }
    }

    /**
     * Appends a strategy to combine multiple search criteria.
     */
    public void addStrategy(ResourceSearchStrategy strategy) {
        if (strategy != null) {
            strategies.add(strategy);
        }
    }

    public void clearStrategies() {
        strategies.clear();
    }

    public List<ResourceSearchStrategy> getStrategies() {
        return Collections.unmodifiableList(strategies);
    }

    /**
     * Executes role authorization filtering followed by all configured search strategies.
     */
    public List<Resource> executeSearch(List<Resource> resources, ResourceSearchCriteria criteria) {
        if (resources == null) {
            return new ArrayList<>();
        }
        List<Resource> current = new ArrayList<>(resources);

        // Enforce Student authorization: students only see studentAccessible resources that are not INACTIVE
        if (criteria != null && User.ROLE_STUDENT.equalsIgnoreCase(criteria.getUserRole())) {
            current = current.stream()
                    .filter(r -> r != null
                            && r.isStudentAccessible()
                            && !Resource.STATUS_INACTIVE.equalsIgnoreCase(r.getAvailabilityStatus()))
                    .collect(Collectors.toList());
        }

        for (ResourceSearchStrategy strategy : strategies) {
            current = strategy.filter(current, criteria);
        }
        return current;
    }

    /**
     * Builds a combined context registering every strategy applicable to the supplied criteria.
     */
    public static ResourceSearchContext buildDefaultCombinedContext(ResourceSearchCriteria criteria) {
        ResourceSearchContext context = new ResourceSearchContext();
        if (criteria == null) {
            return context;
        }
        if (isNonBlank(criteria.getName())) {
            context.addStrategy(new SearchByNameStrategy());
        }
        if (isNonBlank(criteria.getResourceType())) {
            context.addStrategy(new SearchByTypeStrategy());
        }
        if (isNonBlank(criteria.getFaculty()) || isNonBlank(criteria.getDepartment())) {
            context.addStrategy(new SearchByFacultyDepartmentStrategy());
        }
        if (isNonBlank(criteria.getLocation())) {
            context.addStrategy(new SearchByLocationStrategy());
        }
        if (isNonBlank(criteria.getAvailabilityStatus())) {
            context.addStrategy(new SearchByAvailabilityStrategy());
        }
        if (criteria.getDate() != null || criteria.getStartTime() != null
                || criteria.getEndTime() != null || criteria.hasUnavailableConstraints()) {
            context.addStrategy(new SearchByDateTimeStrategy());
        }
        if (criteria.getMinCapacity() != null && criteria.getMinCapacity() > 0) {
            context.addStrategy(new SearchByCapacityStrategy());
        }
        if (isNonBlank(criteria.getEquipmentSpecs())) {
            context.addStrategy(new SearchByEquipmentSpecsStrategy());
        }
        if (isNonBlank(criteria.getCategory())) {
            context.addStrategy(new SearchByCategoryStrategy());
        }
        return context;
    }

    private static boolean isNonBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
