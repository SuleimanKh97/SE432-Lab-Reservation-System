package com.campus.labreservation.model;

/**
 * Concrete resource representing specialized scientific equipment.
 */
public class ScientificEquipmentResource extends Resource {

    private String equipmentModel;
    private String serialNumber;
    private String usageInstructions;
    private String requiredTraining;

    public ScientificEquipmentResource() {
        setResourceType(TYPE_SCIENTIFIC_EQUIPMENT);
    }

    public String getEquipmentModel() {
        return equipmentModel;
    }

    public void setEquipmentModel(String equipmentModel) {
        this.equipmentModel = equipmentModel;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public String getUsageInstructions() {
        return usageInstructions;
    }

    public void setUsageInstructions(String usageInstructions) {
        this.usageInstructions = usageInstructions;
    }

    public String getRequiredTraining() {
        return requiredTraining;
    }

    public void setRequiredTraining(String requiredTraining) {
        this.requiredTraining = requiredTraining;
    }

    @Override
    public String getSpecificSummary() {
        StringBuilder sb = new StringBuilder();
        if (equipmentModel != null && !equipmentModel.trim().isEmpty()) {
            sb.append("Model: ").append(equipmentModel.trim());
        }
        if (serialNumber != null && !serialNumber.trim().isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("S/N: ").append(serialNumber.trim());
        }
        if (requiredTraining != null && !requiredTraining.trim().isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("Training: ").append(requiredTraining.trim());
        }
        return sb.toString();
    }

    @Override
    public String getSpecsSearchText() {
        StringBuilder sb = new StringBuilder();
        if (equipmentModel != null) sb.append(equipmentModel).append(' ');
        if (serialNumber != null) sb.append(serialNumber).append(' ');
        if (usageInstructions != null) sb.append(usageInstructions).append(' ');
        if (requiredTraining != null) sb.append(requiredTraining).append(' ');
        return sb.toString().trim();
    }
}
