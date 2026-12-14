package com.campus.labreservation;

import com.campus.labreservation.dao.AdminConfigDAO;
import com.campus.labreservation.dao.UserDAO;
import com.campus.labreservation.model.Department;
import com.campus.labreservation.model.Faculty;
import com.campus.labreservation.model.ResourceCategory;
import com.campus.labreservation.model.SystemSetting;
import com.campus.labreservation.model.User;
import com.campus.labreservation.testutil.InMemoryLabJdbcDriver;
import com.campus.labreservation.util.DBConnection;
import com.campus.labreservation.util.PasswordUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies user registration, login/password verification, duplicate prevention,
 * profile updates, blocking/unblocking, role updates, and System Admin configuration tables.
 */
class UserAndAdminConfigDAOTest {

    private static final String DB_NAME = "user_admin_test";
    private UserDAO userDAO;
    private AdminConfigDAO configDAO;

    @BeforeEach
    void setUp() {
        InMemoryLabJdbcDriver.resetDatabase(DB_NAME);
        DBConnection.configure(
                InMemoryLabJdbcDriver.class.getName(),
                InMemoryLabJdbcDriver.URL_PREFIX + DB_NAME,
                "test",
                ""
        );
        userDAO = new UserDAO();
        configDAO = new AdminConfigDAO();
    }

    @AfterEach
    void tearDown() {
        DBConnection.resetDefaults();
    }

    @Test
    void registrationLoginDuplicateChecksAndPasswordVerification() throws SQLException {
        User student = new User();
        student.setFullName("Sara Al-Mansoor");
        student.setEmail("Sara@Uni.edu");
        student.setPasswordHash(PasswordUtil.hashPassword("Password123!"));
        student.setRole(User.ROLE_STUDENT);
        student.setFaculty("Faculty of Computing & IT");
        student.setDepartment("Software Engineering");
        student.setUniversityId("STU-2026-001");

        int id = userDAO.createUser(student);
        assertTrue(id > 0);
        assertEquals(id, student.getId());

        // Email lookup is case-insensitive
        User fetched = userDAO.findByEmail("sara@uni.edu");
        assertNotNull(fetched);
        assertEquals("Sara Al-Mansoor", fetched.getFullName());
        assertTrue(PasswordUtil.verifyPassword("Password123!", fetched.getPasswordHash()));
        assertFalse(PasswordUtil.verifyPassword("WrongPass!", fetched.getPasswordHash()));

        // Existence checks
        assertTrue(userDAO.existsByEmail("SARA@UNI.EDU"));
        assertFalse(userDAO.existsByEmailExcludingUser("sara@uni.edu", id));
        assertTrue(userDAO.existsByUniversityId("stu-2026-001"));
        assertFalse(userDAO.existsByUniversityIdExcludingUser("STU-2026-001", id));

        // Duplicate email rejected by DB unique constraint
        User dupEmail = new User();
        dupEmail.setFullName("Duplicate User");
        dupEmail.setEmail("sara@uni.edu");
        dupEmail.setPasswordHash(PasswordUtil.hashPassword("OtherPass123!"));
        dupEmail.setRole(User.ROLE_STUDENT);
        dupEmail.setUniversityId("STU-2026-999");
        assertThrows(SQLException.class, () -> userDAO.createUser(dupEmail));

        // Duplicate university ID rejected by DB unique constraint
        User dupUniId = new User();
        dupUniId.setFullName("Duplicate ID User");
        dupUniId.setEmail("other@uni.edu");
        dupUniId.setPasswordHash(PasswordUtil.hashPassword("OtherPass123!"));
        dupUniId.setRole(User.ROLE_FACULTY);
        dupUniId.setUniversityId("STU-2026-001");
        assertThrows(SQLException.class, () -> userDAO.createUser(dupUniId));
    }

    @Test
    void profileUpdateBlockUnblockRoleChangeAndDelete() throws SQLException {
        User u = new User();
        u.setFullName("Dr. Omar Hassan");
        u.setEmail("omar@uni.edu");
        u.setPasswordHash(PasswordUtil.hashPassword("InitialPass1!"));
        u.setRole(User.ROLE_FACULTY);
        u.setFaculty("Faculty of Engineering");
        u.setDepartment("Electrical Engineering");
        u.setUniversityId("FAC-2026-001");
        int id = userDAO.createUser(u);

        // Update profile + password
        u.setFullName("Prof. Omar Hassan");
        u.setDepartment("Computer Engineering");
        u.setPasswordHash(PasswordUtil.hashPassword("NewPass2026!"));
        assertTrue(userDAO.updateProfile(u));

        User updated = userDAO.findById(id);
        assertEquals("Prof. Omar Hassan", updated.getFullName());
        assertEquals("Computer Engineering", updated.getDepartment());
        assertTrue(PasswordUtil.verifyPassword("NewPass2026!", updated.getPasswordHash()));

        // Block & unblock
        assertEquals(0, userDAO.countBlocked());
        assertTrue(userDAO.setBlocked(id, true));
        assertTrue(userDAO.findById(id).isBlocked());
        assertEquals(1, userDAO.countBlocked());

        assertTrue(userDAO.setBlocked(id, false));
        assertFalse(userDAO.findById(id).isBlocked());
        assertEquals(0, userDAO.countBlocked());

        // Role promotion & findByRole
        assertTrue(userDAO.updateRole(id, User.ROLE_LAB_ADMIN));
        assertEquals(User.ROLE_LAB_ADMIN, userDAO.findById(id).getRole());
        assertEquals(1, userDAO.findByRole(User.ROLE_LAB_ADMIN).size());

        // Delete
        assertTrue(userDAO.deleteUser(id));
        assertNull(userDAO.findById(id));
        assertEquals(0, userDAO.countAll());
    }

    @Test
    void adminConfigManagesFacultiesDepartmentsCategoriesAndSettings() throws SQLException {
        int fId = configDAO.addFaculty("Faculty of Computing & IT");
        int d1 = configDAO.addDepartment(fId, "Software Engineering");
        int d2 = configDAO.addDepartment(fId, "Computer Science");

        List<Faculty> faculties = configDAO.findAllFaculties();
        assertEquals(1, faculties.size());

        List<Department> depts = configDAO.findDepartmentsByFaculty(fId);
        assertEquals(2, depts.size());
        assertEquals("Faculty of Computing & IT", depts.get(0).getFacultyName());

        assertTrue(configDAO.deleteDepartment(d2));
        assertEquals(1, configDAO.findAllDepartments().size());

        // Deleting faculty cascades to its departments
        assertTrue(configDAO.deleteFaculty(fId));
        assertTrue(configDAO.findAllDepartments().isEmpty());

        int catId = configDAO.addCategory("Computing & AI", "GPU labs and clusters");
        List<ResourceCategory> cats = configDAO.findAllCategories();
        assertEquals(1, cats.size());
        assertTrue(configDAO.deleteCategory(catId));
        assertTrue(configDAO.findAllCategories().isEmpty());

        // System settings upsert (insert then update)
        assertEquals("4", configDAO.getSetting("max_reservation_hours", "4"));
        configDAO.upsertSetting("max_reservation_hours", "6", "Max hours per booking");
        assertEquals("6", configDAO.getSetting("max_reservation_hours", "4"));

        configDAO.upsertSetting("max_reservation_hours", "8", null);
        assertEquals("8", configDAO.getSetting("max_reservation_hours", "4"));
        List<SystemSetting> allSettings = configDAO.findAllSettings();
        assertEquals(1, allSettings.size());
        assertEquals("Max hours per booking", allSettings.get(0).getDescription());
    }
}
