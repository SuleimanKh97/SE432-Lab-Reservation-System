package com.campus.labreservation.factory;

import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.ScientificEquipmentResource;

import java.util.Map;

/**
 * Concrete Factory Method implementation for creating {@link ScientificEquipmentResource} instances.
 */
public class ScientificEquipmentFactory extends ResourceFactory {

    @Override
    public Resource createResource(Map<String, String> params) {
        ScientificEquipmentResource equipment = new ScientificEquipmentResource();
        populateCommonFields(equipment, params);
        equipment.setResourceType(Resource.TYPE_SCIENTIFIC_EQUIPMENT);
        equipment.setEquipmentModel(getTrimmed(params, "equipmentModel"));
        equipment.setSerialNumber(getTrimmed(params, "serialNumber"));
        equipment.setUsageInstructions(getTrimmed(params, "usageInstructions"));
        equipment.setRequiredTraining(getTrimmed(params, "requiredTraining"));
        return equipment;
    }
}
