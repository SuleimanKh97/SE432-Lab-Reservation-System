package com.campus.labreservation.model;

/**
 * Concrete resource representing a university laboratory.
 */
public class LaboratoryResource extends Resource {

    private String labNumber;
    private String labSupervisor;
    private Integer availableWorkstations;
    private String supportedActivities;

    public LaboratoryResource() {
        setResourceType(TYPE_LABORATORY);
    }

    public String getLabNumber() {
        return labNumber;
    }

    public void setLabNumber(String labNumber) {
        this.labNumber = labNumber;
    }

    public String getLabSupervisor() {
        return labSupervisor;
    }

    public void setLabSupervisor(String labSupervisor) {
        this.labSupervisor = labSupervisor;
    }

    public Integer getAvailableWorkstations() {
        return availableWorkstations;
    }

    public void setAvailableWorkstations(Integer availableWorkstations) {
        this.availableWorkstations = availableWorkstations;
    }

    public String getSupportedActivities() {
        return supportedActivities;
    }

    public void setSupportedActivities(String supportedActivities) {
        this.supportedActivities = supportedActivities;
    }

    @Override
    public Integer getEffectiveCapacity() {
        Integer base = getCapacity();
        if (base != null && availableWorkstations != null) {
            return Math.max(base, availableWorkstations);
        }
        return base != null ? base : availableWorkstations;
    }

    @Override
    public String getSpecificSummary() {
        StringBuilder sb = new StringBuilder();
        if (labNumber != null && !labNumber.trim().isEmpty()) {
            sb.append("Lab ").append(labNumber.trim());
        }
        if (availableWorkstations != null) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(availableWorkstations).append(" workstations");
        }
        if (labSupervisor != null && !labSupervisor.trim().isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("Supervisor: ").append(labSupervisor.trim());
        }
        if (supportedActivities != null && !supportedActivities.trim().isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(supportedActivities.trim());
        }
        return sb.toString();
    }

    @Override
    public String getSpecsSearchText() {
        StringBuilder sb = new StringBuilder();
        if (labNumber != null) sb.append(labNumber).append(' ');
        if (labSupervisor != null) sb.append(labSupervisor).append(' ');
        if (supportedActivities != null) sb.append(supportedActivities).append(' ');
        if (availableWorkstations != null) sb.append(availableWorkstations).append(" workstations ");
        return sb.toString().trim();
    }
}
