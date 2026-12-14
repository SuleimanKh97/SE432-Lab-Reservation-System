package com.campus.labreservation.controller;

import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.User;
import com.campus.labreservation.util.ValidationUtil;

import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Shared controller helpers for session access, authorization checks, upload directory resolution,
 * and URL encoding.
 */
public final class ControllerHelper {

    public static final String UPLOAD_DIR_PROPERTY = "LAB_UPLOAD_DIR";

    private ControllerHelper() {
    }

    public static User getLoggedUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session != null ? (User) session.getAttribute("loggedUser") : null;
    }

    public static String getUserRole(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return null;
        }
        String role = (String) session.getAttribute("userRole");
        if (role == null) {
            User u = (User) session.getAttribute("loggedUser");
            if (u != null) {
                role = u.getRole();
            }
        }
        return role;
    }

    /**
     * Checks whether {@code user} is allowed to manage (edit/delete/approve/schedule maintenance for)
     * the given {@code resource}.
     * System Admins can manage all resources; Lab Admins can manage resources assigned to them
     * or belonging to their department.
     */
    public static boolean canManageResource(User user, Resource resource) {
        if (user == null || resource == null) {
            return false;
        }
        if (user.isSystemAdmin()) {
            return true;
        }
        if (user.isLabAdmin()) {
            if (resource.getManagedByLabAdminId() != null
                    && resource.getManagedByLabAdminId().intValue() == user.getId()) {
                return true;
            }
            if (ValidationUtil.isNotBlank(user.getDepartment())
                    && ValidationUtil.isNotBlank(resource.getDepartment())
                    && user.getDepartment().trim().equalsIgnoreCase(resource.getDepartment().trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether a Student is allowed to view or reserve {@code resource}.
     * Students may only access resources where {@code studentAccessible == true}
     * and {@code availabilityStatus != INACTIVE}.
     */
    public static boolean isStudentAllowedToAccess(User user, Resource resource) {
        if (resource == null) {
            return false;
        }
        if (user != null && user.isStudent()) {
            return resource.isStudentAccessible()
                    && !Resource.STATUS_INACTIVE.equalsIgnoreCase(resource.getAvailabilityStatus());
        }
        return true;
    }

    /**
     * Resolves the filesystem directory used for storing uploaded resource images.
     */
    public static Path resolveUploadDir(ServletContext servletContext) {
        String override = System.getProperty(UPLOAD_DIR_PROPERTY);
        if (!ValidationUtil.isNotBlank(override)) {
            override = System.getenv(UPLOAD_DIR_PROPERTY);
        }
        if (ValidationUtil.isNotBlank(override)) {
            return Paths.get(override.trim()).toAbsolutePath().normalize();
        }
        if (servletContext != null) {
            String realPath = servletContext.getRealPath("/uploads");
            if (ValidationUtil.isNotBlank(realPath)) {
                return Paths.get(realPath).toAbsolutePath().normalize();
            }
        }
        return Paths.get(System.getProperty("java.io.tmpdir"), "campus-lab-uploads")
                .toAbsolutePath()
                .normalize();
    }

    public static String encodeParam(String value) {
        if (value == null) {
            return "";
        }
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            return value;
        }
    }

    public static String trimParam(HttpServletRequest req, String name) {
        String val = req.getParameter(name);
        return val == null ? null : val.trim();
    }
}
