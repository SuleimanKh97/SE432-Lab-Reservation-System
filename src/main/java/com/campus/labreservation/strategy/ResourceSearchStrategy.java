package com.campus.labreservation.strategy;

import com.campus.labreservation.model.Resource;

import java.util.List;

/**
 * Strategy interface for filtering university resources according to a specific search criterion.
 */
public interface ResourceSearchStrategy {

    /**
     * Filters the provided list of resources according to the criteria.
     *
     * @param resources candidate resources
     * @param criteria  search criteria
     * @return filtered list of matching resources
     */
    List<Resource> filter(List<Resource> resources, ResourceSearchCriteria criteria);
}
