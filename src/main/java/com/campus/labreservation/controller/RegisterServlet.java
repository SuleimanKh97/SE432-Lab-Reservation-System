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
import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;

/**
 * Handles self-registration for Students and Faculty members.
 * Prevents self-registration with administrative roles.
 */
@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();
    private final AdminConfigDAO adminConfigDAO = new AdminConfigDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        loadAcademicDropdowns(req);
        req.getRequestDispatcher("/views/register.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String fullName = ControllerHelper.trimParam(req, "fullName");
        String email = ControllerHelper.trimParam(req, "email");
        String password = req.getParameter("password");
        String confirmPassword = req.getParameter("confirmPassword");
        String faculty = ControllerHelper.trimParam(req, "faculty");
        String department = ControllerHelper.trimParam(req, "department");
        String universityId = ControllerHelper.trimParam(req, "universityId");
        String role = ControllerHelper.trimParam(req, "role");

        if (!ValidationUtil.isNotBlank(fullName)) {
            forwardWithError(req, resp, "Full name is required.");
            return;
        }
        if (!ValidationUtil.isValidEmail(email)) {
            forwardWithError(req, resp, "Please enter a valid university email address.");
            return;
        }
        if (!ValidationUtil.isValidUniversityId(universityId)) {
            forwardWithError(req, resp, "University ID must be 3-50 alphanumeric characters (letters, digits, '-', '_').");
            return;
        }
        if (!ValidationUtil.isNotBlank(faculty) || !ValidationUtil.isNotBlank(department)) {
            forwardWithError(req, resp, "Faculty and department are required.");
            return;
        }
        if (password == null || password.length() < 6) {
            forwardWithError(req, resp, "Password must be at least 6 characters long.");
            return;
        }
        if (!password.equals(confirmPassword)) {
            forwardWithError(req, resp, "Password and confirmation password do not match.");
            return;
        }
        // Strictly allow only STUDENT or FACULTY on self-registration
        if (!ValidationUtil.isValidSelfRegisterRole(role)) {
            forwardWithError(req, resp, "Self-registration is permitted only for Student or Faculty accounts.");
            return;
        }

        try {
            if (userDAO.existsByEmail(email)) {
                forwardWithError(req, resp, "An account with this email address already exists.");
                return;
            }
            if (userDAO.existsByUniversityId(universityId)) {
                forwardWithError(req, resp, "An account with this University ID already exists.");
                return;
            }

            User user = new User();
            user.setFullName(fullName);
            user.setEmail(email.toLowerCase());
            user.setPasswordHash(PasswordUtil.hashPassword(password));
            user.setRole(role.toUpperCase());
            user.setFaculty(faculty);
            user.setDepartment(department);
            user.setUniversityId(universityId);
            user.setBlocked(false);

            userDAO.createUser(user);
            resp.sendRedirect(req.getContextPath() + "/login?registered=true");
        } catch (IllegalArgumentException e) {
            forwardWithError(req, resp, e.getMessage());
        } catch (SQLException e) {
            forwardWithError(req, resp, "Registration failed due to a database error. Please verify your details and try again.");
        }
    }

    private void loadAcademicDropdowns(HttpServletRequest req) {
        try {
            req.setAttribute("faculties", adminConfigDAO.findAllFaculties());
            req.setAttribute("departments", adminConfigDAO.findAllDepartments());
        } catch (SQLException e) {
            req.setAttribute("faculties", Collections.emptyList());
            req.setAttribute("departments", Collections.emptyList());
        }
    }

    private void forwardWithError(HttpServletRequest req, HttpServletResponse resp, String error)
            throws ServletException, IOException {
        loadAcademicDropdowns(req);
        req.setAttribute("error", error);
        req.getRequestDispatcher("/views/register.jsp").forward(req, resp);
    }
}
