package com.campus.labreservation;

import com.campus.labreservation.factory.ComputerWorkstationFactory;
import com.campus.labreservation.factory.LaboratoryFactory;
import com.campus.labreservation.factory.MeetingRoomFactory;
import com.campus.labreservation.factory.ResourceFactory;
import com.campus.labreservation.factory.ScientificEquipmentFactory;
import com.campus.labreservation.model.ComputerWorkstationResource;
import com.campus.labreservation.model.LaboratoryResource;
import com.campus.labreservation.model.MeetingRoomResource;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.ScientificEquipmentResource;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the Factory Method Pattern for creating all four concrete Resource subclasses
 * along with common and type-specific attributes.
 */
class FactoryMethodTest {

    @Test
    void getFactoryResolvesAllFourConcreteFactories() {
        assertTrue(ResourceFactory.getFactory(Resource.TYPE_LABORATORY) instanceof LaboratoryFactory);
        assertTrue(ResourceFactory.getFactory(Resource.TYPE_COMPUTER_WORKSTATION) instanceof ComputerWorkstationFactory);
        assertTrue(ResourceFactory.getFactory(Resource.TYPE_SCIENTIFIC_EQUIPMENT) instanceof ScientificEquipmentFactory);
        assertTrue(ResourceFactory.getFactory(Resource.TYPE_MEETING_ROOM) instanceof MeetingRoomFactory);
        // Case-insensitive and trimmed lookup
        assertTrue(ResourceFactory.getFactory("  laboratory ") instanceof LaboratoryFactory);
    }

    @Test
    void getFactoryRejectsNullBlankOrUnsupportedType() {
        assertThrows(IllegalArgumentException.class, () -> ResourceFactory.getFactory(null));
        assertThrows(IllegalArgumentException.class, () -> ResourceFactory.getFactory("   "));
        assertThrows(IllegalArgumentException.class, () -> ResourceFactory.getFactory("LECTURE_HALL"));
    }

    @Test
    void laboratoryFactoryCreatesLaboratoryResourceWithAllFields() {
        Map<String, String> params = new HashMap<>();
        params.put("id", "10");
        params.put("name", "Embedded Systems Lab");
        params.put("description", "FPGA and microcontroller testing lab");
        params.put("category", "Electronics & Robotics");
        params.put("faculty", "Faculty of Engineering");
        params.put("department", "Electrical Engineering");
        params.put("location", "Building E, Room 112");
        params.put("capacity", "24");
        params.put("availabilityStatus", "AVAILABLE");
        params.put("operatingHours", "08:00-18:00");
        params.put("imagePath", "lab-e112.png");
        params.put("studentAccessible", "true");
        params.put("managedByLabAdminId", "3");
        params.put("labNumber", "EE-112");
        params.put("labSupervisor", "Dr. Omar Hassan");
        params.put("availableWorkstations", "28");
        params.put("supportedActivities", "FPGA Synthesis, Embedded C, Robotics");

        Resource resource = ResourceFactory.create(Resource.TYPE_LABORATORY, params);
        assertNotNull(resource);
        assertTrue(resource instanceof LaboratoryResource);
        LaboratoryResource lab = (LaboratoryResource) resource;

        assertEquals(10, lab.getId());
        assertEquals("Embedded Systems Lab", lab.getName());
        assertEquals(Resource.TYPE_LABORATORY, lab.getResourceType());
        assertEquals("Electronics & Robotics", lab.getCategory());
        assertEquals("Faculty of Engineering", lab.getFaculty());
        assertEquals("Electrical Engineering", lab.getDepartment());
        assertEquals("Building E, Room 112", lab.getLocation());
        assertEquals(Integer.valueOf(24), lab.getCapacity());
        assertEquals(Resource.STATUS_AVAILABLE, lab.getAvailabilityStatus());
        assertEquals("08:00-18:00", lab.getOperatingHours());
        assertEquals("lab-e112.png", lab.getImagePath());
        assertTrue(lab.isStudentAccessible());
        assertEquals(Integer.valueOf(3), lab.getManagedByLabAdminId());

        assertEquals("EE-112", lab.getLabNumber());
        assertEquals("Dr. Omar Hassan", lab.getLabSupervisor());
        assertEquals(Integer.valueOf(28), lab.getAvailableWorkstations());
        assertEquals("FPGA Synthesis, Embedded C, Robotics", lab.getSupportedActivities());
        assertEquals(Integer.valueOf(28), lab.getEffectiveCapacity());
        assertTrue(lab.getSpecificSummary().contains("EE-112"));
        assertTrue(lab.getSpecsSearchText().contains("FPGA"));
    }

    @Test
    void computerWorkstationFactoryCreatesWorkstationResourceWithAllFields() {
        Map<String, String> params = new HashMap<>();
        params.put("name", "AI GPU Workstation 01");
        params.put("description", "Deep learning workstation");
        params.put("faculty", "Faculty of Computing & IT");
        params.put("department", "Computer Science");
        params.put("location", "AI Studio 310");
        params.put("capacity", "2");
        params.put("operatingHours", "08:00-22:00");
        params.put("computerSpecs", "2x NVIDIA RTX 4090, 256GB RAM");
        params.put("installedSoftware", "PyTorch, CUDA 12.2, Docker");
        params.put("operatingSystem", "Ubuntu 22.04 LTS");

        Resource resource = ResourceFactory.create(Resource.TYPE_COMPUTER_WORKSTATION, params);
        assertTrue(resource instanceof ComputerWorkstationResource);
        ComputerWorkstationResource ws = (ComputerWorkstationResource) resource;

        assertEquals(Resource.TYPE_COMPUTER_WORKSTATION, ws.getResourceType());
        assertEquals("2x NVIDIA RTX 4090, 256GB RAM", ws.getComputerSpecs());
        assertEquals("PyTorch, CUDA 12.2, Docker", ws.getInstalledSoftware());
        assertEquals("Ubuntu 22.04 LTS", ws.getOperatingSystem());
        assertEquals(Resource.STATUS_AVAILABLE, ws.getAvailabilityStatus());
        assertTrue(ws.isStudentAccessible());
        assertTrue(ws.getSpecsSearchText().contains("RTX 4090"));
        assertTrue(ws.getSpecsSearchText().contains("PyTorch"));
        assertTrue(ws.getSpecificSummary().contains("Ubuntu 22.04 LTS"));
    }

    @Test
    void scientificEquipmentFactoryCreatesEquipmentResourceWithAllFields() {
        Map<String, String> params = new HashMap<>();
        params.put("name", "Scanning Electron Microscope");
        params.put("faculty", "Faculty of Science");
        params.put("department", "Physics");
        params.put("location", "Science Center B-08");
        params.put("capacity", "2");
        params.put("studentAccessible", "false");
        params.put("availabilityStatus", "UNDER_MAINTENANCE");
        params.put("equipmentModel", "JEOL JSM-IT500HR");
        params.put("serialNumber", "SEM-2024-88412");
        params.put("usageInstructions", "Verify vacuum < 1e-4 Pa");
        params.put("requiredTraining", "Level-2 Electron Microscopy Certification");

        Resource resource = ResourceFactory.create(Resource.TYPE_SCIENTIFIC_EQUIPMENT, params);
        assertTrue(resource instanceof ScientificEquipmentResource);
        ScientificEquipmentResource eq = (ScientificEquipmentResource) resource;

        assertEquals(Resource.TYPE_SCIENTIFIC_EQUIPMENT, eq.getResourceType());
        assertFalse(eq.isStudentAccessible());
        assertEquals(Resource.STATUS_UNDER_MAINTENANCE, eq.getAvailabilityStatus());
        assertEquals("JEOL JSM-IT500HR", eq.getEquipmentModel());
        assertEquals("SEM-2024-88412", eq.getSerialNumber());
        assertEquals("Verify vacuum < 1e-4 Pa", eq.getUsageInstructions());
        assertEquals("Level-2 Electron Microscopy Certification", eq.getRequiredTraining());
        assertTrue(eq.getSpecsSearchText().contains("JSM-IT500HR"));
        assertTrue(eq.getSpecificSummary().contains("SEM-2024-88412"));
    }

    @Test
    void meetingRoomFactoryCreatesMeetingRoomResourceWithAllFields() {
        Map<String, String> params = new HashMap<>();
        params.put("name", "Thesis Defense Room");
        params.put("faculty", "Faculty of Computing & IT");
        params.put("department", "Software Engineering");
        params.put("location", "Building A, Room 401");
        params.put("roomNumber", "A-401");
        params.put("seatingCapacity", "18");
        params.put("availableFacilities", "4K Laser Projector, Smartboard, Video Conferencing");

        Resource resource = ResourceFactory.create(Resource.TYPE_MEETING_ROOM, params);
        assertTrue(resource instanceof MeetingRoomResource);
        MeetingRoomResource room = (MeetingRoomResource) resource;

        assertEquals(Resource.TYPE_MEETING_ROOM, room.getResourceType());
        assertEquals("A-401", room.getRoomNumber());
        assertEquals(Integer.valueOf(18), room.getSeatingCapacity());
        assertEquals("4K Laser Projector, Smartboard, Video Conferencing", room.getAvailableFacilities());
        assertEquals(Integer.valueOf(18), room.getEffectiveCapacity());
        assertTrue(room.getSpecsSearchText().contains("4K Laser Projector"));
        assertTrue(room.getSpecificSummary().contains("A-401"));
    }
}
