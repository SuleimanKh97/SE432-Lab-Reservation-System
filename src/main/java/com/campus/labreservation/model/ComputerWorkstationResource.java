package com.campus.labreservation.model;

/**
 * Concrete resource representing a specialized computer workstation.
 */
public class ComputerWorkstationResource extends Resource {

    private String computerSpecs;
    private String installedSoftware;
    private String operatingSystem;

    public ComputerWorkstationResource() {
        setResourceType(TYPE_COMPUTER_WORKSTATION);
    }

    public String getComputerSpecs() {
        return computerSpecs;
    }

    public void setComputerSpecs(String computerSpecs) {
        this.computerSpecs = computerSpecs;
    }

    public String getInstalledSoftware() {
        return installedSoftware;
    }

    public void setInstalledSoftware(String installedSoftware) {
        this.installedSoftware = installedSoftware;
    }

    public String getOperatingSystem() {
        return operatingSystem;
    }

    public void setOperatingSystem(String operatingSystem) {
        this.operatingSystem = operatingSystem;
    }

    @Override
    public String getSpecificSummary() {
        StringBuilder sb = new StringBuilder();
        if (operatingSystem != null && !operatingSystem.trim().isEmpty()) {
            sb.append(operatingSystem.trim());
        }
        if (computerSpecs != null && !computerSpecs.trim().isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(computerSpecs.trim());
        }
        if (installedSoftware != null && !installedSoftware.trim().isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("Software: ").append(installedSoftware.trim());
        }
        return sb.toString();
    }

    @Override
    public String getSpecsSearchText() {
        StringBuilder sb = new StringBuilder();
        if (computerSpecs != null) sb.append(computerSpecs).append(' ');
        if (installedSoftware != null) sb.append(installedSoftware).append(' ');
        if (operatingSystem != null) sb.append(operatingSystem).append(' ');
        return sb.toString().trim();
    }
}
