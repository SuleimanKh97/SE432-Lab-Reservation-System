package com.campus.labreservation.factory;

import com.campus.labreservation.model.LaboratoryResource;
import com.campus.labreservation.model.Resource;

import java.util.Map;

/**
 * Concrete Factory Method implementation for creating {@link LaboratoryResource} instances.
 */
public class LaboratoryFactory extends ResourceFactory {

    @Override
    public Resource createResource(Map<String, String> params) {
        LaboratoryResource lab = new LaboratoryResource();
        populateCommonFields(lab, params);
        lab.setResourceType(Resource.TYPE_LABORATORY);
        lab.setLabNumber(getTrimmed(params, "labNumber"));
        lab.setLabSupervisor(getTrimmed(params, "labSupervisor"));
        lab.setAvailableWorkstations(parseIntOrNull(params, "availableWorkstations"));
        lab.setSupportedActivities(getTrimmed(params, "supportedActivities"));
        return lab;
    }
}
