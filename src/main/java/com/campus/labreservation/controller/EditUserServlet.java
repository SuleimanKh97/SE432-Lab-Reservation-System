package com.campus.labreservation.controller;

import com.campus.labreservation.dao.AdminConfigDAO;
import com.campus.labreservation.dao.UserDAO;
import com.campus.labreservation.model.User;
import com.campus.labreservation.util.ValidationUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;

/**
 * Allows System Administrators to edit a user's profile, institutional affiliation, role, and blocked status.
 */
@WebServlet("/admin/users/edit")
public class EditUserServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();
    private final AdminConfigDAO adminConfigDAO = new AdminConfigDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer id = ValidationUtil.parseIntOrNull(req.getParameter("id"));
        if (id == null || id <= 0) {
            resp.sendRedirect(req.getContextPath() + "/admin/users?error="
                    + ControllerHelper.encodeParam("Invalid user ID."));
            return;
        }

        try {
            User target = userDAO.findById(id);
            if (target == null) {
                resp.sendRedirect(req.getContextPath() + "/admin/users?error="
                        + ControllerHelper.encodeParam("User not found."));
                return;
            }
            loadDropdowns(req);
            req.setAttribute("editUser", target);
            req.setAttribute("user", target);
            req.getRequestDispatcher("/views/edit-user.jsp").forward(req, resp);
        } catch (SQLException e) {
            resp.sendRedirect(req.getContextPath() + "/admin/users?error="
                    + ControllerHelper.encodeParam("Unable to load user details."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null || !loggedUser.isSystemAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "System Administrator role required.");
            return;
        }

        Integer id = ValidationUtil.parseIntOrNull(req.getParameter("id"));
        if (id == null || id <= 0) {
            resp.sendRedirect(req.getContextPath() + "/admin/users?error="
                    + ControllerHelper.encodeParam("Invalid user ID."));
            return;
        }

        String fullName = ControllerHelper.trimParam(req, "fullName");
        String email = ControllerHelper.trimParam(req, "email");
        String universityId = ControllerHelper.trimParam(req, "universityId");
        String role = ControllerHelper.trimParam(req, "role");
        String faculty = ControllerHelper.trimParam(req, "faculty");
        String department = ControllerHelper.trimParam(req, "department");
        boolean blocked = "true".equalsIgnoreCase(req.getParameter("blocked"))
                || "on".equalsIgnoreCase(req.getParameter("blocked"))
                || "1".equals(req.getParameter("blocked"));

        try {
            User existing = userDAO.findById(id);
            if (existing == null) {
                resp.sendRedirect(req.getContextPath() + "/admin/users?error="
                        + ControllerHelper.encodeParam("User not found."));
                return;
            }

            if (!ValidationUtil.isNotBlank(fullName)) {
                forwardWithError(req, resp, existing, "Full name is required.");
                return;
            }
            if (!ValidationUtil.isValidEmail(email)) {
                forwardWithError(req, resp, existing, "A valid email address is required.");
                return;
            }
            if (!ValidationUtil.isValidUniversityId(universityId)) {
                forwardWithError(req, resp, existing, "A valid University ID is required.");
                return;
            }
            if (!ValidationUtil.isValidRole(role)) {
                forwardWithError(req, resp, existing, "Invalid role selected.");
                return;
            }

            if (existing.getId() == loggedUser.getId()) {
                if (blocked) {
                    forwardWithError(req, resp, existing, "You cannot block your own administrator account.");
                    return;
                }
                if (!User.ROLE_SYSTEM_ADMIN.equalsIgnoreCase(role)) {
                    forwardWithError(req, resp, existing, "You cannot demote your own System Administrator role.");
                    return;
                }
            }

            if (userDAO.existsByEmailExcludingUser(email, existing.getId())) {
                forwardWithError(req, resp, existing, "Another user already uses this email address.");
                return;
            }
            if (userDAO.existsByUniversityIdExcludingUser(universityId, existing.getId())) {
                forwardWithError(req, resp, existing, "Another user already uses this University ID.");
                return;
            }

            existing.setFullName(fullName);
            existing.setEmail(email.toLowerCase());
            existing.setUniversityId(universityId);
            existing.setRole(role.toUpperCase());
            existing.setFaculty(faculty);
            existing.setDepartment(department);
            existing.setBlocked(blocked);

            userDAO.updateUserByAdmin(existing);

            // Refresh session if admin edited their own profile details
            if (existing.getId() == loggedUser.getId()) {
                HttpSession session = req.getSession(false);
                if (session != null) {
                    session.setAttribute("loggedUser", userDAO.findById(existing.getId()));
                    session.setAttribute("userRole", existing.getRole());
                }
            }

            resp.sendRedirect(req.getContextPath() + "/admin/users?success="
                    + ControllerHelper.encodeParam("User '" + existing.getFullName() + "' updated successfully."));
        } catch (IllegalArgumentException e) {
            resp.sendRedirect(req.getContextPath() + "/admin/users?error="
                    + ControllerHelper.encodeParam(e.getMessage()));
        } catch (SQLException e) {
            resp.sendRedirect(req.getContextPath() + "/admin/users?error="
                    + ControllerHelper.encodeParam("Unable to update user due to a database error."));
        }
    }

    private void loadDropdowns(HttpServletRequest req) {
        try {
            req.setAttribute("faculties", adminConfigDAO.findAllFaculties());
            req.setAttribute("departments", adminConfigDAO.findAllDepartments());
        } catch (SQLException e) {
            req.setAttribute("faculties", Collections.emptyList());
            req.setAttribute("departments", Collections.emptyList());
        }
    }

    private void forwardWithError(HttpServletRequest req, HttpServletResponse resp, User target, String error)
            throws ServletException, IOException {
        loadDropdowns(req);
        req.setAttribute("editUser", target);
        req.setAttribute("user", target);
        req.setAttribute("error", error);
        req.getRequestDispatcher("/views/edit-user.jsp").forward(req, resp);
    }
}
