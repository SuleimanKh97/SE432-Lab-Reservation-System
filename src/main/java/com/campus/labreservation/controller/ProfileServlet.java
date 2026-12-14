package com.campus.labreservation.controller;

import com.campus.labreservation.dao.AdminConfigDAO;
import com.campus.labreservation.dao.UserDAO;
import com.campus.labreservation.model.User;
import com.campus.labreservation.util.PasswordUtil;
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
 * Allows authenticated users to view and update their own profile details and password.
 */
@WebServlet("/profile")
public class ProfileServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();
    private final AdminConfigDAO adminConfigDAO = new AdminConfigDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        loadDropdowns(req);
        req.getRequestDispatcher("/views/profile.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String fullName = ControllerHelper.trimParam(req, "fullName");
        String faculty = ControllerHelper.trimParam(req, "faculty");
        String department = ControllerHelper.trimParam(req, "department");
        String universityId = ControllerHelper.trimParam(req, "universityId");
        String currentPassword = req.getParameter("currentPassword");
        String newPassword = req.getParameter("newPassword");

        if (!ValidationUtil.isNotBlank(fullName)) {
            forwardWithMessage(req, resp, null, "Full name is required.");
            return;
        }
        if (!ValidationUtil.isValidUniversityId(universityId)) {
            forwardWithMessage(req, resp, null, "University ID must be 3-50 valid characters.");
            return;
        }

        try {
            if (userDAO.existsByUniversityIdExcludingUser(universityId, loggedUser.getId())) {
                forwardWithMessage(req, resp, null, "Another user is already registered with this University ID.");
                return;
            }

            User dbUser = userDAO.findById(loggedUser.getId());
            if (dbUser == null) {
                resp.sendRedirect(req.getContextPath() + "/logout");
                return;
            }

            String updatedPasswordHash = null;
            if (ValidationUtil.isNotBlank(newPassword)) {
                if (!ValidationUtil.isNotBlank(currentPassword)
                        || !PasswordUtil.verifyPassword(currentPassword, dbUser.getPasswordHash())) {
                    forwardWithMessage(req, resp, null, "Current password is incorrect.");
                    return;
                }
                if (newPassword.length() < 6) {
                    forwardWithMessage(req, resp, null, "New password must be at least 6 characters long.");
                    return;
                }
                updatedPasswordHash = PasswordUtil.hashPassword(newPassword);
            }

            User toUpdate = new User();
            toUpdate.setId(loggedUser.getId());
            toUpdate.setFullName(fullName);
            toUpdate.setFaculty(faculty);
            toUpdate.setDepartment(department);
            toUpdate.setUniversityId(universityId);
            toUpdate.setPasswordHash(updatedPasswordHash);

            userDAO.updateProfile(toUpdate);

            User refreshed = userDAO.findById(loggedUser.getId());
            HttpSession session = req.getSession(false);
            if (session != null && refreshed != null) {
                session.setAttribute("loggedUser", refreshed);
                session.setAttribute("userRole", refreshed.getRole());
            }

            forwardWithMessage(req, resp, "Profile updated successfully.", null);
        } catch (IllegalArgumentException e) {
            forwardWithMessage(req, resp, null, e.getMessage());
        } catch (SQLException e) {
            forwardWithMessage(req, resp, null, "Failed to update profile due to a database error.");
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

    private void forwardWithMessage(HttpServletRequest req, HttpServletResponse resp, String success, String error)
            throws ServletException, IOException {
        loadDropdowns(req);
        if (success != null) {
            req.setAttribute("success", success);
        }
        if (error != null) {
            req.setAttribute("error", error);
        }
        req.getRequestDispatcher("/views/profile.jsp").forward(req, resp);
    }
}
