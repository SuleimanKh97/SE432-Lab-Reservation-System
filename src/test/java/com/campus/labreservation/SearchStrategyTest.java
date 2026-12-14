package com.campus.labreservation;

import com.campus.labreservation.factory.ResourceFactory;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.User;
import com.campus.labreservation.strategy.ResourceSearchContext;
import com.campus.labreservation.strategy.ResourceSearchCriteria;
import com.campus.labreservation.strategy.SearchByAvailabilityStrategy;
import com.campus.labreservation.strategy.SearchByCapacityStrategy;
import com.campus.labreservation.strategy.SearchByCategoryStrategy;
import com.campus.labreservation.strategy.SearchByDateTimeStrategy;
import com.campus.labreservation.strategy.SearchByEquipmentSpecsStrategy;
import com.campus.labreservation.strategy.SearchByFacultyDepartmentStrategy;
import com.campus.labreservation.strategy.SearchByLocationStrategy;
import com.campus.labreservation.strategy.SearchByNameStrategy;
import com.campus.labreservation.strategy.SearchByTypeStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the Strategy Pattern across all 8 required strategies (plus Category),
 * multi-criteria combined searches, and Student role authorization filtering.
 */
class SearchStrategyTest {

    private List<Resource> catalog;

    @BeforeEach
    void setUpCatalog() {
        Map<String, String> labParams = new HashMap<>();
        labParams.put("id", "1");
        labParams.put("name", "Software Engineering Lab");
        labParams.put("description", "Agile capstone and distributed systems laboratory");
        labParams.put("category", "Computing & AI");
        labParams.put("faculty", "Faculty of Computing & IT");
        labParams.put("department", "Software Engineering");
        labParams.put("location", "Building A, Room 204");
        labParams.put("capacity", "32");
        labParams.put("availabilityStatus", Resource.STATUS_AVAILABLE);
        labParams.put("operatingHours", "08:00-20:00");
        labParams.put("studentAccessible", "true");
        labParams.put("labNumber", "SE-204");
        labParams.put("availableWorkstations", "32");
        labParams.put("supportedActivities", "Java, Docker, Kubernetes");

        Map<String, String> wsParams = new HashMap<>();
        wsParams.put("id", "2");
        wsParams.put("name", "Deep Learning GPU Workstation");
        wsParams.put("description", "High-memory AI training machine");
        wsParams.put("category", "Computing & AI");
        wsParams.put("faculty", "Faculty of Computing & IT");
        wsParams.put("department", "Computer Science");
        wsParams.put("location", "Building A, AI Studio 310");
        wsParams.put("capacity", "2");
        wsParams.put("availabilityStatus", Resource.STATUS_AVAILABLE);
        wsParams.put("operatingHours", "08:00-22:00");
        wsParams.put("studentAccessible", "true");
        wsParams.put("computerSpecs", "2x NVIDIA RTX 4090, 256GB RAM");
        wsParams.put("installedSoftware", "PyTorch, TensorFlow, CUDA 12.2");
        wsParams.put("operatingSystem", "Ubuntu 22.04 LTS");

        Map<String, String> semParams = new HashMap<>();
        semParams.put("id", "3");
        semParams.put("name", "Scanning Electron Microscope");
        semParams.put("description", "Nanoscale material characterization");
        semParams.put("category", "Analytical Instruments");
        semParams.put("faculty", "Faculty of Science");
        semParams.put("department", "Physics");
        semParams.put("location", "Science Center, B-08");
        semParams.put("capacity", "2");
        semParams.put("availabilityStatus", Resource.STATUS_AVAILABLE);
        semParams.put("operatingHours", "09:00-17:00");
        semParams.put("studentAccessible", "false"); // Faculty/Admin only
        semParams.put("equipmentModel", "JEOL JSM-IT500HR");
        semParams.put("serialNumber", "SEM-88412");
        semParams.put("requiredTraining", "Level-2 Electron Microscopy");

        Map<String, String> roomParams = new HashMap<>();
        roomParams.put("id", "4");
        roomParams.put("name", "Thesis Defense Room");
        roomParams.put("description", "Conference room with recording suite");
        roomParams.put("category", "Collaboration Spaces");
        roomParams.put("faculty", "Faculty of Engineering");
        roomParams.put("department", "Electrical Engineering");
        roomParams.put("location", "Engineering Wing, Room 401");
        roomParams.put("availabilityStatus", Resource.STATUS_UNDER_MAINTENANCE);
        roomParams.put("operatingHours", "08:00-18:00");
        roomParams.put("studentAccessible", "true");
        roomParams.put("roomNumber", "E-401");
        roomParams.put("seatingCapacity", "16");
        roomParams.put("availableFacilities", "4K Laser Projector, Smartboard");

        Map<String, String> inactiveParams = new HashMap<>();
        inactiveParams.put("id", "5");
        inactiveParams.put("name", "Decommissioned Legacy Lab");
        inactiveParams.put("category", "Computing & AI");
        inactiveParams.put("faculty", "Faculty of Computing & IT");
        inactiveParams.put("department", "Software Engineering");
        inactiveParams.put("location", "Building A, Room 101");
        inactiveParams.put("capacity", "20");
        inactiveParams.put("availabilityStatus", Resource.STATUS_INACTIVE);
        inactiveParams.put("operatingHours", "08:00-16:00");
        inactiveParams.put("studentAccessible", "true");

        catalog = Arrays.asList(
                ResourceFactory.create(Resource.TYPE_LABORATORY, labParams),
                ResourceFactory.create(Resource.TYPE_COMPUTER_WORKSTATION, wsParams),
                ResourceFactory.create(Resource.TYPE_SCIENTIFIC_EQUIPMENT, semParams),
                ResourceFactory.create(Resource.TYPE_MEETING_ROOM, roomParams),
                ResourceFactory.create(Resource.TYPE_LABORATORY, inactiveParams)
        );
    }

    @Test
    void searchByNameStrategyMatchesCaseInsensitively() {
        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setName("microscope");
        ResourceSearchContext ctx = new ResourceSearchContext(new SearchByNameStrategy());

        List<Resource> results = ctx.executeSearch(catalog, criteria);
        assertEquals(1, results.size());
        assertEquals(3, results.get(0).getId());
    }

    @Test
    void searchByTypeStrategyFiltersExactType() {
        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setResourceType(Resource.TYPE_COMPUTER_WORKSTATION);
        ResourceSearchContext ctx = new ResourceSearchContext(new SearchByTypeStrategy());

        List<Resource> results = ctx.executeSearch(catalog, criteria);
        assertEquals(1, results.size());
        assertEquals(2, results.get(0).getId());
    }

    @Test
    void searchByFacultyAndDepartmentStrategyFiltersBothOrEither() {
        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setFaculty("Faculty of Computing & IT");
        criteria.setDepartment("Computer Science");
        ResourceSearchContext ctx = new ResourceSearchContext(new SearchByFacultyDepartmentStrategy());

        List<Resource> results = ctx.executeSearch(catalog, criteria);
        assertEquals(1, results.size());
        assertEquals(2, results.get(0).getId());
    }

    @Test
    void searchByLocationStrategyMatchesSubstring() {
        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setLocation("Science Center");
        ResourceSearchContext ctx = new ResourceSearchContext(new SearchByLocationStrategy());

        List<Resource> results = ctx.executeSearch(catalog, criteria);
        assertEquals(1, results.size());
        assertEquals(3, results.get(0).getId());
    }

    @Test
    void searchByAvailabilityStrategyFiltersByStatus() {
        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setAvailabilityStatus(Resource.STATUS_UNDER_MAINTENANCE);
        ResourceSearchContext ctx = new ResourceSearchContext(new SearchByAvailabilityStrategy());

        List<Resource> results = ctx.executeSearch(catalog, criteria);
        assertEquals(1, results.size());
        assertEquals(4, results.get(0).getId());
    }

    @Test
    void searchByDateTimeStrategyRespectsOperatingHoursStatusAndConflicts() {
        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setDate(LocalDate.of(2026, 12, 20));
        criteria.setStartTime(LocalTime.of(18, 0));
        criteria.setEndTime(LocalTime.of(20, 0));
        // Mark resource #1 as booked/maintenance-blocked in that slot
        criteria.setUnavailableResourceIds(new HashSet<>(Collections.singletonList(1)));

        ResourceSearchContext ctx = new ResourceSearchContext(new SearchByDateTimeStrategy());
        List<Resource> results = ctx.executeSearch(catalog, criteria);

        // #1 excluded by unavailableResourceIds
        // #2 INCLUDED (AVAILABLE, operatingHours 08:00-22:00 covers 18:00-20:00)
        // #3 excluded (operatingHours 09:00-17:00 does NOT cover 18:00-20:00)
        // #4 excluded (UNDER_MAINTENANCE)
        // #5 excluded (INACTIVE)
        assertEquals(1, results.size());
        assertEquals(2, results.get(0).getId());
    }

    @Test
    void searchByDateTimeStrategyReturnsEmptyWhenEndNotAfterStart() {
        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setDate(LocalDate.of(2026, 12, 20));
        criteria.setStartTime(LocalTime.of(14, 0));
        criteria.setEndTime(LocalTime.of(12, 0));

        List<Resource> results = new SearchByDateTimeStrategy().filter(catalog, criteria);
        assertTrue(results.isEmpty());
    }

    @Test
    void searchByCapacityStrategyChecksBaseAndSubtypeCapacities() {
        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setMinCapacity(16);
        ResourceSearchContext ctx = new ResourceSearchContext(new SearchByCapacityStrategy());

        List<Resource> results = ctx.executeSearch(catalog, criteria);
        // #1 (32), #4 (seatingCapacity 16), #5 (20)
        assertEquals(3, results.size());
        assertTrue(results.stream().anyMatch(r -> r.getId() == 1));
        assertTrue(results.stream().anyMatch(r -> r.getId() == 4));
        assertTrue(results.stream().anyMatch(r -> r.getId() == 5));
    }

    @Test
    void searchByEquipmentSpecsStrategySearchesSubtypeSpecsAndDescription() {
        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setEquipmentSpecs("RTX 4090");
        ResourceSearchContext ctx = new ResourceSearchContext(new SearchByEquipmentSpecsStrategy());

        List<Resource> results = ctx.executeSearch(catalog, criteria);
        assertEquals(1, results.size());
        assertEquals(2, results.get(0).getId());

        // Also match MeetingRoom facilities
        criteria.setEquipmentSpecs("Smartboard");
        results = ctx.executeSearch(catalog, criteria);
        assertEquals(1, results.size());
        assertEquals(4, results.get(0).getId());

        // Also match ScientificEquipment model
        criteria.setEquipmentSpecs("JSM-IT500HR");
        results = ctx.executeSearch(catalog, criteria);
        assertEquals(1, results.size());
        assertEquals(3, results.get(0).getId());
    }

    @Test
    void searchByCategoryStrategyFiltersByCategory() {
        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setCategory("Analytical Instruments");
        ResourceSearchContext ctx = new ResourceSearchContext(new SearchByCategoryStrategy());

        List<Resource> results = ctx.executeSearch(catalog, criteria);
        assertEquals(1, results.size());
        assertEquals(3, results.get(0).getId());
    }

    @Test
    void combinedMultiCriteriaSearchAppliesAllRelevantStrategies() {
        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setFaculty("Faculty of Computing & IT");
        criteria.setLocation("Building A");
        criteria.setAvailabilityStatus(Resource.STATUS_AVAILABLE);
        criteria.setEquipmentSpecs("Kubernetes");
        criteria.setMinCapacity(25);
        criteria.setDate(LocalDate.of(2026, 12, 21));
        criteria.setStartTime(LocalTime.of(10, 0));
        criteria.setEndTime(LocalTime.of(12, 0));
        criteria.setUserRole(User.ROLE_STUDENT);

        ResourceSearchContext ctx = ResourceSearchContext.buildDefaultCombinedContext(criteria);
        assertTrue(ctx.getStrategies().size() >= 6);

        List<Resource> results = ctx.executeSearch(catalog, criteria);
        assertEquals(1, results.size());
        assertEquals(1, results.get(0).getId());
    }

    @Test
    void studentRoleAuthorizationHidesRestrictedAndInactiveResources() {
        ResourceSearchCriteria studentCriteria = new ResourceSearchCriteria();
        studentCriteria.setUserRole(User.ROLE_STUDENT);

        List<Resource> studentVisible = ResourceSearchContext
                .buildDefaultCombinedContext(studentCriteria)
                .executeSearch(catalog, studentCriteria);

        // #3 (studentAccessible=false) and #5 (INACTIVE) must be excluded for STUDENT
        assertEquals(3, studentVisible.size());
        assertFalse(studentVisible.stream().anyMatch(r -> r.getId() == 3));
        assertFalse(studentVisible.stream().anyMatch(r -> r.getId() == 5));

        // FACULTY sees all 5 resources (including studentAccessible=false SEM-500)
        ResourceSearchCriteria facultyCriteria = new ResourceSearchCriteria();
        facultyCriteria.setUserRole(User.ROLE_FACULTY);
        List<Resource> facultyVisible = ResourceSearchContext
                .buildDefaultCombinedContext(facultyCriteria)
                .executeSearch(catalog, facultyCriteria);
        assertEquals(5, facultyVisible.size());
        assertTrue(facultyVisible.stream().anyMatch(r -> r.getId() == 3));
    }
}
