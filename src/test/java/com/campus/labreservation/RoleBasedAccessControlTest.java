package com.campus.labreservation;

import com.campus.labreservation.controller.ControllerHelper;
import com.campus.labreservation.dao.UserDAO;
import com.campus.labreservation.factory.ResourceFactory;
import com.campus.labreservation.filter.AuthFilter;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.User;
import com.campus.labreservation.testutil.InMemoryLabJdbcDriver;
import com.campus.labreservation.util.DBConnection;
import com.campus.labreservation.util.PasswordUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies Role-Based Access Control (RBAC) via {@link AuthFilter} and {@link ControllerHelper},
 * blocked-user session invalidation, student resource authorization boundaries, Lab Admin scope
 * enforcement, and PreparedStatement-only SQL injection safety across all DAOs.
 */
class RoleBasedAccessControlTest {

    private static final String DB_NAME = "rbac_test";
    private UserDAO userDAO;
    private AuthFilter authFilter;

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
        authFilter = new AuthFilter(userDAO);
    }

    @AfterEach
    void tearDown() {
        DBConnection.resetDefaults();
    }

    @Test
    void publicRoutesBypassAuthenticationWhileProtectedRoutesRedirectToLogin() throws Exception {
        assertTrue(AuthFilter.isPublicPath("/"));
        assertTrue(AuthFilter.isPublicPath("/index.jsp"));
        assertTrue(AuthFilter.isPublicPath("/login"));
        assertTrue(AuthFilter.isPublicPath("/register"));
        assertTrue(AuthFilter.isPublicPath("/css/style.css"));
        assertTrue(AuthFilter.isPublicPath("/js/app.js"));
        assertTrue(AuthFilter.isPublicPath("/images/og-preview.png"));
        assertTrue(AuthFilter.isPublicPath("/images/apple-touch-icon.png"));
        assertTrue(AuthFilter.isPublicPath("/favicon.svg"));
        assertTrue(AuthFilter.isPublicPath("/favicon.ico"));
        assertTrue(AuthFilter.isPublicPath("/site.webmanifest"));
        assertTrue(AuthFilter.isPublicPath("/robots.txt"));
        assertTrue(AuthFilter.isPublicPath("/uploads/lab.png"));

        assertFalse(AuthFilter.isPublicPath("/resources"));
        assertFalse(AuthFilter.isPublicPath("/reservations/my"));
        assertFalse(AuthFilter.isPublicPath("/admin/users"));

        // Public request passes filter chain without session
        AtomicBoolean chainCalled = new AtomicBoolean(false);
        AtomicReference<String> redirected = new AtomicReference<>();
        AtomicInteger errorCode = new AtomicInteger(0);

        HttpServletRequest pubReq = mockRequest("/app", "/app/login", null);
        HttpServletResponse pubResp = mockResponse(redirected, errorCode);
        authFilter.doFilter(pubReq, pubResp, (req, res) -> chainCalled.set(true));
        assertTrue(chainCalled.get());
        assertNull(redirected.get());

        // Metadata and crawler assets pass filter chain without session or redirect
        String[] crawlerPaths = {
                "/app/images/og-preview.png",
                "/app/images/apple-touch-icon.png",
                "/app/favicon.svg",
                "/app/favicon.ico",
                "/app/site.webmanifest",
                "/app/robots.txt"
        };
        for (String crawlerPath : crawlerPaths) {
            chainCalled.set(false);
            redirected.set(null);
            errorCode.set(0);
            authFilter.doFilter(
                    mockRequest("/app", crawlerPath, null),
                    mockResponse(redirected, errorCode),
                    (req, res) -> chainCalled.set(true));
            assertTrue(chainCalled.get(), "Expected public crawler access for " + crawlerPath);
            assertNull(redirected.get(), "Expected no redirect for " + crawlerPath);
        }

        // Protected request without session redirects to /login
        chainCalled.set(false);
        HttpServletRequest protReq = mockRequest("/app", "/app/resources", null);
        HttpServletResponse protResp = mockResponse(redirected, errorCode);
        authFilter.doFilter(protReq, protResp, (req, res) -> chainCalled.set(true));
        assertFalse(chainCalled.get());
        assertEquals("/app/login", redirected.get());
    }

    @Test
    void binaryStaticPathsSkipResponseCharacterEncoding() throws Exception {
        assertTrue(AuthFilter.isBinaryStaticPath("/images/og-preview.png"));
        assertTrue(AuthFilter.isBinaryStaticPath("/favicon.ico"));
        assertTrue(AuthFilter.isBinaryStaticPath("/uploads/lab.png"));
        assertFalse(AuthFilter.isBinaryStaticPath("/login"));
        assertFalse(AuthFilter.isBinaryStaticPath("/images/logo.svg"));

        AtomicReference<String> redirected = new AtomicReference<>();
        AtomicInteger errorCode = new AtomicInteger(0);
        AtomicReference<String> encoding = new AtomicReference<>();

        authFilter.doFilter(
                mockRequest("/app", "/app/images/og-preview.png", null),
                mockResponse(redirected, errorCode, encoding),
                (req, res) -> {});
        assertNull(encoding.get(), "Binary image response must not force UTF-8 charset");

        encoding.set(null);
        authFilter.doFilter(
                mockRequest("/app", "/app/favicon.ico", null),
                mockResponse(redirected, errorCode, encoding),
                (req, res) -> {});
        assertNull(encoding.get(), "favicon.ico response must not force UTF-8 charset");

        encoding.set(null);
        authFilter.doFilter(
                mockRequest("/app", "/app/login", null),
                mockResponse(redirected, errorCode, encoding),
                (req, res) -> {});
        assertEquals("UTF-8", encoding.get(), "HTML routes must keep UTF-8 charset");

        encoding.set(null);
        authFilter.doFilter(
                mockRequest("/app", "/app/images/logo.svg", null),
                mockResponse(redirected, errorCode, encoding),
                (req, res) -> {});
        assertEquals("UTF-8", encoding.get(), "SVG routes must keep UTF-8 charset");
    }

    @Test
    void roleRouteMatrixEnforcedStrictlyAcrossAllFourRoles() throws Exception {
        // STUDENT
        assertTrue(AuthFilter.isAuthorized("/student/home", User.ROLE_STUDENT));
        assertTrue(AuthFilter.isAuthorized("/resources", User.ROLE_STUDENT));
        assertTrue(AuthFilter.isAuthorized("/reservations/my", User.ROLE_STUDENT));
        assertFalse(AuthFilter.isAuthorized("/faculty/home", User.ROLE_STUDENT));
        assertFalse(AuthFilter.isAuthorized("/lab-admin/home", User.ROLE_STUDENT));
        assertFalse(AuthFilter.isAuthorized("/admin/users", User.ROLE_STUDENT));
        assertFalse(AuthFilter.isAuthorized("/resources/add", User.ROLE_STUDENT));
        assertFalse(AuthFilter.isAuthorized("/reservations/manage", User.ROLE_STUDENT));
        assertFalse(AuthFilter.isAuthorized("/maintenance", User.ROLE_STUDENT));

        // FACULTY
        assertTrue(AuthFilter.isAuthorized("/faculty/home", User.ROLE_FACULTY));
        assertFalse(AuthFilter.isAuthorized("/student/home", User.ROLE_FACULTY));
        assertFalse(AuthFilter.isAuthorized("/resources/add", User.ROLE_FACULTY));
        assertFalse(AuthFilter.isAuthorized("/admin/settings", User.ROLE_FACULTY));

        // LAB_ADMIN
        assertTrue(AuthFilter.isAuthorized("/lab-admin/home", User.ROLE_LAB_ADMIN));
        assertTrue(AuthFilter.isAuthorized("/resources/add", User.ROLE_LAB_ADMIN));
        assertTrue(AuthFilter.isAuthorized("/resources/edit", User.ROLE_LAB_ADMIN));
        assertTrue(AuthFilter.isAuthorized("/resources/history", User.ROLE_LAB_ADMIN));
        assertTrue(AuthFilter.isAuthorized("/reservations/manage", User.ROLE_LAB_ADMIN));
        assertTrue(AuthFilter.isAuthorized("/reservations/action", User.ROLE_LAB_ADMIN));
        assertTrue(AuthFilter.isAuthorized("/maintenance", User.ROLE_LAB_ADMIN));
        assertFalse(AuthFilter.isAuthorized("/admin/users", User.ROLE_LAB_ADMIN));
        assertFalse(AuthFilter.isAuthorized("/admin/settings", User.ROLE_LAB_ADMIN));

        // SYSTEM_ADMIN
        assertTrue(AuthFilter.isAuthorized("/admin/home", User.ROLE_SYSTEM_ADMIN));
        assertTrue(AuthFilter.isAuthorized("/admin/users", User.ROLE_SYSTEM_ADMIN));
        assertTrue(AuthFilter.isAuthorized("/admin/settings", User.ROLE_SYSTEM_ADMIN));
        assertTrue(AuthFilter.isAuthorized("/resources/add", User.ROLE_SYSTEM_ADMIN));
        assertTrue(AuthFilter.isAuthorized("/reservations/manage", User.ROLE_SYSTEM_ADMIN));
        assertTrue(AuthFilter.isAuthorized("/maintenance", User.ROLE_SYSTEM_ADMIN));
        assertFalse(AuthFilter.isAuthorized("/student/home", User.ROLE_SYSTEM_ADMIN));

        // End-to-end AuthFilter doFilter returns HTTP 403 for Student accessing /admin/users
        User student = createAndPersistUser("Student", "st@uni.edu", User.ROLE_STUDENT, "STU-100");
        MockSessionState sessionState = new MockSessionState(student);
        AtomicBoolean chainCalled = new AtomicBoolean(false);
        AtomicReference<String> redirected = new AtomicReference<>();
        AtomicInteger errorCode = new AtomicInteger(0);

        authFilter.doFilter(
                mockRequest("/app", "/app/admin/users", sessionState.asProxy()),
                mockResponse(redirected, errorCode),
                (req, res) -> chainCalled.set(true));

        assertFalse(chainCalled.get());
        assertEquals(HttpServletResponse.SC_FORBIDDEN, errorCode.get());
    }

    @Test
    void blockedUserSessionIsInvalidatedImmediatelyOnNextRequest() throws Exception {
        User student = createAndPersistUser("Blocked Student", "blk@uni.edu", User.ROLE_STUDENT, "STU-BLK");
        MockSessionState sessionState = new MockSessionState(student);

        // Admin blocks user in DB while user still holds an active session
        assertTrue(userDAO.setBlocked(student.getId(), true));

        AtomicBoolean chainCalled = new AtomicBoolean(false);
        AtomicReference<String> redirected = new AtomicReference<>();
        AtomicInteger errorCode = new AtomicInteger(0);

        authFilter.doFilter(
                mockRequest("/app", "/app/resources", sessionState.asProxy()),
                mockResponse(redirected, errorCode),
                (req, res) -> chainCalled.set(true));

        assertFalse(chainCalled.get());
        assertTrue(sessionState.invalidated, "Session must be invalidated when user is blocked");
        assertNotNull(redirected.get());
        assertTrue(redirected.get().startsWith("/app/login?error="));
    }

    @Test
    void studentAuthorizationAndLabAdminScopeHelpersEnforceBoundaries() {
        User student = new User();
        student.setId(1);
        student.setRole(User.ROLE_STUDENT);

        User faculty = new User();
        faculty.setId(2);
        faculty.setRole(User.ROLE_FACULTY);

        User labAdmin = new User();
        labAdmin.setId(3);
        labAdmin.setRole(User.ROLE_LAB_ADMIN);
        labAdmin.setDepartment("Software Engineering");

        User sysAdmin = new User();
        sysAdmin.setId(4);
        sysAdmin.setRole(User.ROLE_SYSTEM_ADMIN);

        Map<String, String> restrictedParams = new HashMap<>();
        restrictedParams.put("name", "SEM Microscope");
        restrictedParams.put("department", "Physics");
        restrictedParams.put("studentAccessible", "false");
        restrictedParams.put("availabilityStatus", Resource.STATUS_AVAILABLE);
        Resource restricted = ResourceFactory.create(Resource.TYPE_SCIENTIFIC_EQUIPMENT, restrictedParams);

        Map<String, String> inactiveParams = new HashMap<>();
        inactiveParams.put("name", "Old Lab");
        inactiveParams.put("department", "Software Engineering");
        inactiveParams.put("studentAccessible", "true");
        inactiveParams.put("availabilityStatus", Resource.STATUS_INACTIVE);
        Resource inactive = ResourceFactory.create(Resource.TYPE_LABORATORY, inactiveParams);

        Map<String, String> openParams = new HashMap<>();
        openParams.put("name", "SE Lab");
        openParams.put("department", "Software Engineering");
        openParams.put("studentAccessible", "true");
        openParams.put("availabilityStatus", Resource.STATUS_AVAILABLE);
        openParams.put("managedByLabAdminId", "3");
        Resource open = ResourceFactory.create(Resource.TYPE_LABORATORY, openParams);

        assertFalse(ControllerHelper.isStudentAllowedToAccess(student, restricted));
        assertFalse(ControllerHelper.isStudentAllowedToAccess(student, inactive));
        assertTrue(ControllerHelper.isStudentAllowedToAccess(student, open));
        assertTrue(ControllerHelper.isStudentAllowedToAccess(faculty, restricted));

        assertFalse(ControllerHelper.canManageResource(student, open));
        assertFalse(ControllerHelper.canManageResource(faculty, open));
        assertTrue(ControllerHelper.canManageResource(labAdmin, open));
        assertTrue(ControllerHelper.canManageResource(labAdmin, inactive)); // same department
        assertFalse(ControllerHelper.canManageResource(labAdmin, restricted)); // Physics, not managed by #3
        assertTrue(ControllerHelper.canManageResource(sysAdmin, restricted));
    }

    @Test
    void allDaoSourceFilesUsePreparedStatementExclusively() throws IOException {
        Path daoDir = Paths.get("src", "main", "java", "com", "campus", "labreservation", "dao");
        assertTrue(Files.isDirectory(daoDir), "DAO directory must exist");

        try (Stream<Path> files = Files.list(daoDir)) {
            List<Path> javaFiles = files
                    .filter(p -> p.toString().endsWith(".java"))
                    .collect(Collectors.toList());
            assertTrue(javaFiles.size() >= 5, "Expected all 5 DAO classes");

            for (Path file : javaFiles) {
                String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                assertFalse(content.contains("createStatement("),
                        "DAO must not use raw Statement (SQL injection risk): " + file.getFileName());
                assertTrue(content.contains("prepareStatement("),
                        "DAO must use PreparedStatement: " + file.getFileName());
            }
        }
    }

    private User createAndPersistUser(String name, String email, String role, String uniId) throws SQLException {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(PasswordUtil.hashPassword("Password123!"));
        u.setRole(role);
        u.setFaculty("Faculty of Computing & IT");
        u.setDepartment("Software Engineering");
        u.setUniversityId(uniId);
        userDAO.createUser(u);
        return u;
    }

    private static final class MockSessionState {
        final Map<String, Object> attrs = new HashMap<>();
        boolean invalidated = false;

        MockSessionState(User user) {
            attrs.put("loggedUser", user);
            attrs.put("userRole", user.getRole());
        }

        HttpSession asProxy() {
            return (HttpSession) Proxy.newProxyInstance(
                    HttpSession.class.getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getAttribute":
                                return attrs.get(args[0]);
                            case "setAttribute":
                                attrs.put((String) args[0], args[1]);
                                return null;
                            case "invalidate":
                                invalidated = true;
                                attrs.clear();
                                return null;
                            default:
                                return null;
                        }
                    }
            );
        }
    }

    private static HttpServletRequest mockRequest(final String ctx, final String uri, final HttpSession session) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getContextPath":
                            return ctx;
                        case "getRequestURI":
                            return uri;
                        case "getSession":
                            return session;
                        default:
                            return null;
                    }
                }
        );
    }

    private static HttpServletResponse mockResponse(final AtomicReference<String> redirectTarget,
                                                    final AtomicInteger errorCode) {
        return mockResponse(redirectTarget, errorCode, null);
    }

    private static HttpServletResponse mockResponse(final AtomicReference<String> redirectTarget,
                                                    final AtomicInteger errorCode,
                                                    final AtomicReference<String> characterEncoding) {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "sendRedirect":
                            redirectTarget.set((String) args[0]);
                            return null;
                        case "sendError":
                            errorCode.set((Integer) args[0]);
                            return null;
                        case "setCharacterEncoding":
                            if (characterEncoding != null) {
                                characterEncoding.set((String) args[0]);
                            }
                            return null;
                        default:
                            return null;
                    }
                }
        );
    }
}
