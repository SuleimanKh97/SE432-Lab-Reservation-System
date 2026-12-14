package com.campus.labreservation.strategy;

import com.campus.labreservation.model.Resource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Filters resources by faculty and/or department (case-insensitive match).
 */
public class SearchByFacultyDepartmentStrategy implements ResourceSearchStrategy {

    @Override
    public List<Resource> filter(List<Resource> resources, ResourceSearchCriteria criteria) {
        if (resources == null) {
            return new ArrayList<>();
        }
        if (criteria == null) {
            return new ArrayList<>(resources);
        }
        String faculty = criteria.getFaculty() != null ? criteria.getFaculty().trim().toLowerCase() : "";
        String department = criteria.getDepartment() != null ? criteria.getDepartment().trim().toLowerCase() : "";
        if (faculty.isEmpty() && department.isEmpty()) {
            return new ArrayList<>(resources);
        }
        return resources.stream()
                .filter(r -> {
                    if (r == null) {
                        return false;
                    }
                    boolean facultyMatch = faculty.isEmpty()
                            || (r.getFaculty() != null && r.getFaculty().toLowerCase().contains(faculty));
                    boolean deptMatch = department.isEmpty()
                            || (r.getDepartment() != null && r.getDepartment().toLowerCase().contains(department));
                    return facultyMatch && deptMatch;
                })
                .collect(Collectors.toList());
    }
}
