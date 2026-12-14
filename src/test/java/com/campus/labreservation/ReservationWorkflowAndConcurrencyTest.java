package com.campus.labreservation;

import com.campus.labreservation.dao.MaintenanceDAO;
import com.campus.labreservation.dao.ReservationDAO;
import com.campus.labreservation.dao.ResourceDAO;
import com.campus.labreservation.dao.UserDAO;
import com.campus.labreservation.factory.ResourceFactory;
import com.campus.labreservation.model.ComputerWorkstationResource;
import com.campus.labreservation.model.LaboratoryResource;
import com.campus.labreservation.model.MaintenanceSchedule;
import com.campus.labreservation.model.MeetingRoomResource;
import com.campus.labreservation.model.Reservation;
import com.campus.labreservation.model.ReservationApprovalHistory;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.ScientificEquipmentResource;
import com.campus.labreservation.model.User;
import com.campus.labreservation.strategy.ResourceSearchContext;
import com.campus.labreservation.strategy.ResourceSearchCriteria;
import com.campus.labreservation.testutil.InMemoryLabJdbcDriver;
import com.campus.labreservation.util.DBConnection;
import com.campus.labreservation.util.PasswordUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies:
 * <ul>
 *     <li>Transactional resource CRUD across all 4 Factory-created subclasses</li>
 *     <li>Reservation lifecycle: submission, approval, rejection with reason, completion, cancellation</li>
 *     <li>Overlap prevention, maintenance window blocking, operating-hours enforcement</li>
 *     <li>Multi-threaded simultaneous concurrent booking protection (exactly 1 winner)</li>
 *     <li>Database transaction integrity and atomic rollback on mid-transaction failure</li>
 *     <li>Approval history audit trail atomicity</li>
 * </ul>
 */
class ReservationWorkflowAndConcurrencyTest {

    private static final String DB_NAME = "reservation_workflow_test";

    private UserDAO userDAO;
    private ResourceDAO resourceDAO;
    private ReservationDAO reservationDAO;
    private MaintenanceDAO maintenanceDAO;

    private int student1Id;
    private int student2Id;
    private int facultyId;
    private int labAdminId;
    private int labResourceId;

    @BeforeEach
    void setUp() throws SQLException {
        InMemoryLabJdbcDriver.resetDatabase(DB_NAME);
        DBConnection.configure(
                InMemoryLabJdbcDriver.class.getName(),
                InMemoryLabJdbcDriver.URL_PREFIX + DB_NAME,
                "test",
                ""
        );
        userDAO = new UserDAO();
        resourceDAO = new ResourceDAO();
        reservationDAO = new ReservationDAO();
        maintenanceDAO = new MaintenanceDAO();

        student1Id = insertUser("Student One", "s1@uni.edu", User.ROLE_STUDENT, "STU-001");
        student2Id = insertUser("Student Two", "s2@uni.edu", User.ROLE_STUDENT, "STU-002");
        facultyId = insertUser("Dr. Faculty", "fac@uni.edu", User.ROLE_FACULTY, "FAC-001");
        labAdminId = insertUser("Eng. Lab Admin", "labadmin@uni.edu", User.ROLE_LAB_ADMIN, "LAB-001");

        Map<String, String> labParams = new HashMap<>();
        labParams.put("name", "Software Engineering Lab");
        labParams.put("description", "SE432 primary laboratory");
        labParams.put("category", "Computing & AI");
        labParams.put("faculty", "Faculty of Computing & IT");
        labParams.put("department", "Software Engineering");
        labParams.put("location", "Building A, Room 204");
        labParams.put("capacity", "30");
        labParams.put("availabilityStatus", Resource.STATUS_AVAILABLE);
        labParams.put("operatingHours", "08:00-20:00");
        labParams.put("studentAccessible", "true");
        labParams.put("managedByLabAdminId", String.valueOf(labAdminId));
        labParams.put("labNumber", "SE-204");
        labParams.put("labSupervisor", "Eng. Lab Admin");
        labParams.put("availableWorkstations", "30");
        labParams.put("supportedActivities", "Java, Testing, Docker");

        Resource lab = ResourceFactory.create(Resource.TYPE_LABORATORY, labParams);
        labResourceId = resourceDAO.createResource(lab);
    }

    @AfterEach
    void tearDown() {
        DBConnection.resetDefaults();
    }

    private int insertUser(String name, String email, String role, String uniId) throws SQLException {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(PasswordUtil.hashPassword("Password123!"));
        u.setRole(role);
        u.setFaculty("Faculty of Computing & IT");
        u.setDepartment("Software Engineering");
        u.setUniversityId(uniId);
        return userDAO.createUser(u);
    }

    @Test
    void resourceDaoPersistsAndReconstructsAllFourSubtypesViaFactory() throws SQLException {
        Map<String, String> wsParams = new HashMap<>();
        wsParams.put("name", "GPU Workstation 01");
        wsParams.put("operatingHours", "08:00-22:00");
        wsParams.put("computerSpecs", "RTX 4090, 128GB RAM");
        wsParams.put("installedSoftware", "PyTorch, CUDA");
        wsParams.put("operatingSystem", "Ubuntu 22.04");
        int wsId = resourceDAO.createResource(ResourceFactory.create(Resource.TYPE_COMPUTER_WORKSTATION, wsParams));

        Map<String, String> eqParams = new HashMap<>();
        eqParams.put("name", "SEM-500");
        eqParams.put("studentAccessible", "false");
        eqParams.put("equipmentModel", "JEOL JSM-IT500HR");
        eqParams.put("serialNumber", "SN-999");
        eqParams.put("usageInstructions", "Verify vacuum");
        eqParams.put("requiredTraining", "Level-2 Safety");
        int eqId = resourceDAO.createResource(ResourceFactory.create(Resource.TYPE_SCIENTIFIC_EQUIPMENT, eqParams));

        Map<String, String> mrParams = new HashMap<>();
        mrParams.put("name", "Seminar Room 401");
        mrParams.put("roomNumber", "A-401");
        mrParams.put("seatingCapacity", "16");
        mrParams.put("availableFacilities", "4K Projector, Smartboard");
        int mrId = resourceDAO.createResource(ResourceFactory.create(Resource.TYPE_MEETING_ROOM, mrParams));

        assertTrue(resourceDAO.findById(labResourceId) instanceof LaboratoryResource);

        Resource fetchedWs = resourceDAO.findById(wsId);
        assertTrue(fetchedWs instanceof ComputerWorkstationResource);
        assertEquals("Ubuntu 22.04", ((ComputerWorkstationResource) fetchedWs).getOperatingSystem());

        Resource fetchedEq = resourceDAO.findById(eqId);
        assertTrue(fetchedEq instanceof ScientificEquipmentResource);
        assertFalse(fetchedEq.isStudentAccessible());
        assertEquals("JEOL JSM-IT500HR", ((ScientificEquipmentResource) fetchedEq).getEquipmentModel());

        Resource fetchedMr = resourceDAO.findById(mrId);
        assertTrue(fetchedMr instanceof MeetingRoomResource);
        assertEquals(Integer.valueOf(16), ((MeetingRoomResource) fetchedMr).getSeatingCapacity());

        assertEquals(4, resourceDAO.countAll());
    }

    @Test
    void fullReservationLifecycleApprovalCompletionRejectionAndCancellation() throws SQLException {
        LocalDate futureDate = LocalDate.now().plusDays(5);

        // 1. Submit -> Approve -> Complete
        Reservation r1 = buildReservation(student1Id, labResourceId, futureDate,
                LocalTime.of(10, 0), LocalTime.of(12, 0), "Capstone integration test");
        int r1Id = reservationDAO.createReservationAtomic(r1);
        assertEquals(Reservation.STATUS_PENDING_APPROVAL, reservationDAO.findById(r1Id).getStatus());

        assertTrue(reservationDAO.approveReservationAtomic(r1Id, labAdminId, "Approved by lab admin"));
        Reservation approved = reservationDAO.findById(r1Id);
        assertEquals(Reservation.STATUS_APPROVED, approved.getStatus());
        assertEquals(Integer.valueOf(labAdminId), approved.getApprovedBy());

        assertTrue(reservationDAO.completeReservation(r1Id, labAdminId));
        assertEquals(Reservation.STATUS_COMPLETED, reservationDAO.findById(r1Id).getStatus());

        List<ReservationApprovalHistory> h1 = reservationDAO.findApprovalHistory(r1Id);
        assertEquals(3, h1.size());
        assertNull(h1.get(0).getPreviousStatus());
        assertEquals(Reservation.STATUS_PENDING_APPROVAL, h1.get(0).getNewStatus());
        assertEquals(Reservation.STATUS_APPROVED, h1.get(1).getNewStatus());
        assertEquals(Reservation.STATUS_COMPLETED, h1.get(2).getNewStatus());

        // 2. Submit -> Reject with mandatory reason
        Reservation r2 = buildReservation(facultyId, labResourceId, futureDate,
                LocalTime.of(13, 0), LocalTime.of(15, 0), "Department workshop");
        int r2Id = reservationDAO.createReservationAtomic(r2);

        // Blank rejection reason must fail
        assertThrows(IllegalArgumentException.class,
                () -> reservationDAO.rejectReservation(r2Id, labAdminId, "   "));

        assertTrue(reservationDAO.rejectReservation(r2Id, labAdminId, "Lab reserved for exam setup"));
        Reservation rejected = reservationDAO.findById(r2Id);
        assertEquals(Reservation.STATUS_REJECTED, rejected.getStatus());
        assertEquals("Lab reserved for exam setup", rejected.getRejectionReason());

        // Rejected slot is immediately free for re-booking
        Reservation r2Rebook = buildReservation(student2Id, labResourceId, futureDate,
                LocalTime.of(13, 0), LocalTime.of(15, 0), "Rebooked slot");
        int r2RebookId = reservationDAO.createReservationAtomic(r2Rebook);
        assertTrue(r2RebookId > 0);

        // 3. Unauthorized user cannot cancel another user's reservation
        assertThrows(SecurityException.class,
                () -> reservationDAO.cancelReservation(r2RebookId, student1Id, false));

        // 4. Owner cancels future reservation -> frees slot immediately
        assertTrue(reservationDAO.cancelReservation(r2RebookId, student2Id, false));
        assertEquals(Reservation.STATUS_CANCELLED, reservationDAO.findById(r2RebookId).getStatus());

        // Slot 13:00-15:00 can now be booked again
        Reservation r3 = buildReservation(student1Id, labResourceId, futureDate,
                LocalTime.of(13, 0), LocalTime.of(15, 0), "Booked after cancellation");
        int r3Id = reservationDAO.createReservationAtomic(r3);
        assertTrue(r3Id > 0);

        // 5. Past-start reservation cannot be cancelled by regular user, but CAN be cancelled by admin
        Reservation pastRes = buildReservation(student1Id, labResourceId, LocalDate.now().minusDays(1),
                LocalTime.of(9, 0), LocalTime.of(10, 0), "Past session");
        int pastId = reservationDAO.createReservationAtomic(pastRes);
        assertThrows(IllegalStateException.class,
                () -> reservationDAO.cancelReservation(pastId, student1Id, false));
        assertTrue(reservationDAO.cancelReservation(pastId, labAdminId, true));
        assertEquals(Reservation.STATUS_CANCELLED, reservationDAO.findById(pastId).getStatus());

        // Utilization stats reflect approved/completed hours accurately
        Map<String, Object> utilStats = resourceDAO.getResourceUtilizationStats(labResourceId);
        assertEquals(1, utilStats.get("completedCount"));
        assertEquals(2.0, (Double) utilStats.get("totalApprovedHours"), 0.01);
    }

    @Test
    void preventsOverlappingReservationsMaintenanceConflictsAndOutOfHoursBookings() throws SQLException {
        LocalDate date = LocalDate.now().plusDays(7);

        // Book 10:00-12:00
        Reservation base = buildReservation(student1Id, labResourceId, date,
                LocalTime.of(10, 0), LocalTime.of(12, 0), "Base slot");
        int baseId = reservationDAO.createReservationAtomic(base);
        assertTrue(baseId > 0);

        // Exact overlap rejected
        assertThrows(IllegalStateException.class, () -> reservationDAO.createReservationAtomic(
                buildReservation(student2Id, labResourceId, date, LocalTime.of(10, 0), LocalTime.of(12, 0), "Exact")));

        // Partial overlaps rejected
        assertThrows(IllegalStateException.class, () -> reservationDAO.createReservationAtomic(
                buildReservation(student2Id, labResourceId, date, LocalTime.of(9, 0), LocalTime.of(11, 0), "Start overlap")));
        assertThrows(IllegalStateException.class, () -> reservationDAO.createReservationAtomic(
                buildReservation(student2Id, labResourceId, date, LocalTime.of(11, 0), LocalTime.of(13, 0), "End overlap")));
        assertThrows(IllegalStateException.class, () -> reservationDAO.createReservationAtomic(
                buildReservation(student2Id, labResourceId, date, LocalTime.of(9, 0), LocalTime.of(14, 0), "Encompassing")));

        // Adjacent non-overlapping slot 12:00-14:00 succeeds
        int adjId = reservationDAO.createReservationAtomic(
                buildReservation(student2Id, labResourceId, date, LocalTime.of(12, 0), LocalTime.of(14, 0), "Adjacent"));
        assertTrue(adjId > 0);

        // Outside operating hours (08:00-20:00) rejected
        assertThrows(IllegalStateException.class, () -> reservationDAO.createReservationAtomic(
                buildReservation(student2Id, labResourceId, date, LocalTime.of(19, 0), LocalTime.of(21, 0), "After closing")));

        // Schedule maintenance on 15:00-17:00
        MaintenanceSchedule maint = new MaintenanceSchedule();
        maint.setResourceId(labResourceId);
        maint.setScheduledBy(labAdminId);
        maint.setMaintenanceDate(date);
        maint.setStartTime(LocalTime.of(15, 0));
        maint.setEndTime(LocalTime.of(17, 0));
        maint.setReason("Network switch firmware upgrade");
        maint.setStatus(MaintenanceSchedule.STATUS_SCHEDULED);
        int maintId = maintenanceDAO.createSchedule(maint);
        assertTrue(maintId > 0);

        // Reservation overlapping scheduled maintenance is blocked
        IllegalStateException maintEx = assertThrows(IllegalStateException.class,
                () -> reservationDAO.createReservationAtomic(
                        buildReservation(facultyId, labResourceId, date, LocalTime.of(15, 30), LocalTime.of(16, 30), "During maint")));
        assertTrue(maintEx.getMessage().toLowerCase().contains("maintenance"));

        // Maintenance subsequently scheduled over an existing PENDING reservation blocks approval!
        MaintenanceSchedule maintOverPending = new MaintenanceSchedule();
        maintOverPending.setResourceId(labResourceId);
        maintOverPending.setScheduledBy(labAdminId);
        maintOverPending.setMaintenanceDate(date);
        maintOverPending.setStartTime(LocalTime.of(10, 30));
        maintOverPending.setEndTime(LocalTime.of(11, 30));
        maintOverPending.setReason("Emergency UPS repair");
        maintenanceDAO.createSchedule(maintOverPending);

        assertThrows(IllegalStateException.class,
                () -> reservationDAO.approveReservationAtomic(baseId, labAdminId, "Try approve over maintenance"));

        // Date/Time strategy integrates with findUnavailableResourceIdsForSlot
        Set<Integer> unavailable = reservationDAO.findUnavailableResourceIdsForSlot(
                date, LocalTime.of(15, 0), LocalTime.of(16, 0));
        assertTrue(unavailable.contains(labResourceId));

        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setDate(date);
        criteria.setStartTime(LocalTime.of(15, 0));
        criteria.setEndTime(LocalTime.of(16, 0));
        criteria.setUnavailableResourceIds(unavailable);
        List<Resource> availableNow = ResourceSearchContext
                .buildDefaultCombinedContext(criteria)
                .executeSearch(resourceDAO.findAll(), criteria);
        assertTrue(availableNow.isEmpty());

        // Unavailable resource status blocks new reservations
        resourceDAO.updateAvailabilityStatus(labResourceId, Resource.STATUS_UNDER_MAINTENANCE);
        assertThrows(IllegalStateException.class, () -> reservationDAO.createReservationAtomic(
                buildReservation(student1Id, labResourceId, date.plusDays(1), LocalTime.of(9, 0), LocalTime.of(10, 0), "Maint status")));
    }

    @Test
    void preventsApprovingOverlappingReservation() throws SQLException {
        LocalDate date = LocalDate.now().plusDays(9);

        // First reservation submitted and approved for 10:00-12:00
        Reservation first = buildReservation(student1Id, labResourceId, date,
                LocalTime.of(10, 0), LocalTime.of(12, 0), "First approved booking");
        int firstId = reservationDAO.createReservationAtomic(first);
        assertTrue(reservationDAO.approveReservationAtomic(firstId, labAdminId, "Approved first"));

        // Simulate a pre-existing overlapping PENDING_APPROVAL row (e.g., from concurrent/legacy data)
        int overlappingPendingId;
        String insertSql = "INSERT INTO reservations "
                + "(user_id, resource_id, reservation_date, start_time, end_time, purpose, status, rejection_reason, approved_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, NULL, NULL)";
        try (java.sql.Connection conn = DBConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(insertSql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, student2Id);
            ps.setInt(2, labResourceId);
            ps.setDate(3, java.sql.Date.valueOf(date));
            ps.setTime(4, java.sql.Time.valueOf(LocalTime.of(11, 0)));
            ps.setTime(5, java.sql.Time.valueOf(LocalTime.of(13, 0)));
            ps.setString(6, "Overlapping pending request");
            ps.setString(7, Reservation.STATUS_PENDING_APPROVAL);
            ps.executeUpdate();
            try (java.sql.ResultSet keys = ps.getGeneratedKeys()) {
                assertTrue(keys.next());
                overlappingPendingId = keys.getInt(1);
            }
        }

        // approveReservationAtomic must refuse to approve the overlapping pending reservation
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> reservationDAO.approveReservationAtomic(overlappingPendingId, labAdminId, "Should fail"));
        assertTrue(ex.getMessage().toLowerCase().contains("overlap"));
        assertEquals(Reservation.STATUS_PENDING_APPROVAL, reservationDAO.findById(overlappingPendingId).getStatus());
    }

    @Test
    void simultaneousConcurrentReservationRequestsAllowExactlyOneWinner() throws Exception {
        final int threadCount = 12;
        final LocalDate targetDate = LocalDate.now().plusDays(10);
        final LocalTime start = LocalTime.of(10, 0);
        final LocalTime end = LocalTime.of(12, 0);

        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);
        List<Future<Throwable>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final int userId = (i % 2 == 0) ? student1Id : student2Id;
            final int workerNum = i;
            Callable<Throwable> task = () -> {
                readyLatch.countDown();
                startGate.await(5, TimeUnit.SECONDS);
                try {
                    Reservation r = buildReservation(userId, labResourceId, targetDate, start, end,
                            "Concurrent request #" + workerNum);
                    reservationDAO.createReservationAtomic(r);
                    successCount.incrementAndGet();
                    return null;
                } catch (IllegalStateException conflict) {
                    conflictCount.incrementAndGet();
                    return null;
                } catch (Throwable unexpected) {
                    return unexpected;
                }
            };
            futures.add(pool.submit(task));
        }

        assertTrue(readyLatch.await(5, TimeUnit.SECONDS), "All worker threads should be ready");
        startGate.countDown(); // Release all threads simultaneously

        for (Future<Throwable> f : futures) {
            Throwable err = f.get(10, TimeUnit.SECONDS);
            assertNull(err, "No unexpected exception should occur during concurrent booking: " + err);
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));

        assertEquals(1, successCount.get(), "EXACTLY ONE concurrent reservation request must succeed");
        assertEquals(threadCount - 1, conflictCount.get(), "All other concurrent requests must fail cleanly with conflict");

        List<Reservation> persisted = reservationDAO.findByResourceId(labResourceId);
        assertEquals(1, persisted.size());
        assertEquals(Reservation.STATUS_PENDING_APPROVAL, persisted.get(0).getStatus());
        assertEquals(1, reservationDAO.findApprovalHistory(persisted.get(0).getId()).size());
    }

    @Test
    void databaseTransactionIntegrityRollsBackAtomicallyOnFailure() throws SQLException {
        // 1. Mid-transaction failure during ResourceDAO.createResource (subtype insert fails)
        int resourcesBefore = resourceDAO.countAll();
        Map<String, String> params = new HashMap<>();
        params.put("name", "Rollback Test Lab");
        params.put("labNumber", "RB-01");
        Resource lab = ResourceFactory.create(Resource.TYPE_LABORATORY, params);

        InMemoryLabJdbcDriver.injectNextFailure(DB_NAME, "INSERT INTO laboratories");
        assertThrows(SQLException.class, () -> resourceDAO.createResource(lab));

        assertEquals(0, lab.getId(), "Failed createResource must reset resource ID");
        assertEquals(resourcesBefore, resourceDAO.countAll(), "Base resource insert must be rolled back atomically");

        // 2. Mid-transaction failure during ReservationDAO.createReservationAtomic (history insert fails)
        LocalDate date = LocalDate.now().plusDays(12);
        Reservation r = buildReservation(student1Id, labResourceId, date,
                LocalTime.of(9, 0), LocalTime.of(11, 0), "Rollback reservation test");

        InMemoryLabJdbcDriver.injectNextFailure(DB_NAME, "INSERT INTO reservation_approval_history");
        assertThrows(SQLException.class, () -> reservationDAO.createReservationAtomic(r));

        assertTrue(reservationDAO.findByResourceId(labResourceId).isEmpty(),
                "Reservation insert must be rolled back atomically when approval history insert fails");

        // 3. Mid-transaction failure during approveReservationAtomic (history insert fails)
        int resId = reservationDAO.createReservationAtomic(r);
        InMemoryLabJdbcDriver.injectNextFailure(DB_NAME, "INSERT INTO reservation_approval_history");
        assertThrows(SQLException.class, () -> reservationDAO.approveReservationAtomic(resId, labAdminId, "Approve"));

        Reservation afterFailedApprove = reservationDAO.findById(resId);
        assertEquals(Reservation.STATUS_PENDING_APPROVAL, afterFailedApprove.getStatus(),
                "Reservation status must roll back to PENDING_APPROVAL if history insert fails");
        assertNull(afterFailedApprove.getApprovedBy());
    }

    private Reservation buildReservation(int userId, int resourceId, LocalDate date,
                                         LocalTime start, LocalTime end, String purpose) {
        Reservation r = new Reservation();
        r.setUserId(userId);
        r.setResourceId(resourceId);
        r.setReservationDate(date);
        r.setStartTime(start);
        r.setEndTime(end);
        r.setPurpose(purpose);
        return r;
    }
}
