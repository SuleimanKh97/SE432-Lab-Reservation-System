package com.campus.labreservation.controller;

import com.campus.labreservation.dao.UserDAO;
import com.campus.labreservation.model.User;
import com.campus.labreservation.util.ValidationUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

/**
 * System Administrator user management servlet (list users, block/unblock, role assignment, delete).
 */
@WebServlet("/admin/users")
public class AdminUsersServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            List<User> users = userDAO.findAll();
            req.setAttribute("users", users);
        } catch (SQLException e) {
            req.setAttribute("users", Collections.emptyList());
            req.setAttribute("error", "Unable to load users from database.");
        }
        req.getRequestDispatcher("/views/admin-users.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null || !loggedUser.isSystemAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "System Administrator role required.");
            return;
        }

        String action = ControllerHelper.trimParam(req, "action");
        Integer targetUserId = ValidationUtil.parseIntOrNull(req.getParameter("userId"));
        if (targetUserId == null) {
            targetUserId = ValidationUtil.parseIntOrNull(req.getParameter("id"));
        }

        if (!ValidationUtil.isNotBlank(action) || targetUserId == null || targetUserId <= 0) {
            redirectError(req, resp, "Invalid user management request.");
            return;
        }

        if (targetUserId.intValue() == loggedUser.getId()) {
            redirectError(req, resp, "You cannot block, delete, or change the role of your own admin account.");
            return;
        }

        try {
            switch (action.toLowerCase()) {
                case "block":
                    userDAO.setBlocked(targetUserId, true);
                    redirectSuccess(req, resp, "User account blocked successfully.");
                    break;
                case "unblock":
                    userDAO.setBlocked(targetUserId, false);
                    redirectSuccess(req, resp, "User account unblocked successfully.");
                    break;
                case "delete":
                    userDAO.deleteUser(targetUserId);
                    redirectSuccess(req, resp, "User account deleted successfully.");
                    break;
                case "role":
                    String newRole = ControllerHelper.trimParam(req, "role");
                    if (!ValidationUtil.isValidRole(newRole)) {
                        redirectError(req, resp, "Invalid role selected.");
                        return;
                    }
                    userDAO.updateRole(targetUserId, newRole.toUpperCase());
                    redirectSuccess(req, resp, "User role updated to " + newRole.toUpperCase() + ".");
                    break;
                default:
                    redirectError(req, resp, "Unsupported action: " + action);
                    break;
            }
        } catch (IllegalArgumentException e) {
            redirectError(req, resp, e.getMessage());
        } catch (SQLException e) {
            redirectError(req, resp, "User update failed due to a database error.");
        }
    }

    private void redirectSuccess(HttpServletRequest req, HttpServletResponse resp, String msg) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/admin/users?success=" + ControllerHelper.encodeParam(msg));
    }

    private void redirectError(HttpServletRequest req, HttpServletResponse resp, String msg) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/admin/users?error=" + ControllerHelper.encodeParam(msg));
    }
}
