package com.campus.labreservation.factory;

import com.campus.labreservation.model.ComputerWorkstationResource;
import com.campus.labreservation.model.Resource;

import java.util.Map;

/**
 * Concrete Factory Method implementation for creating {@link ComputerWorkstationResource} instances.
 */
public class ComputerWorkstationFactory extends ResourceFactory {

    @Override
    public Resource createResource(Map<String, String> params) {
        ComputerWorkstationResource workstation = new ComputerWorkstationResource();
        populateCommonFields(workstation, params);
        workstation.setResourceType(Resource.TYPE_COMPUTER_WORKSTATION);
        workstation.setComputerSpecs(getTrimmed(params, "computerSpecs"));
        workstation.setInstalledSoftware(getTrimmed(params, "installedSoftware"));
        workstation.setOperatingSystem(getTrimmed(params, "operatingSystem"));
        return workstation;
    }
}
