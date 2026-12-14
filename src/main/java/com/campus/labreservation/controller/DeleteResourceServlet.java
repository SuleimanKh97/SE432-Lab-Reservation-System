package com.campus.labreservation.controller;

import com.campus.labreservation.dao.ResourceDAO;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.User;
import com.campus.labreservation.util.ValidationUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Deletes a resource after verifying administrator ownership/role permissions.
 */
@WebServlet("/resources/delete")
public class DeleteResourceServlet extends HttpServlet {

    private final ResourceDAO resourceDAO = new ResourceDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        Integer id = ValidationUtil.parseIntOrNull(req.getParameter("id"));
        if (id == null || id <= 0) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam("Invalid resource ID."));
            return;
        }

        try {
            Resource existing = resourceDAO.findById(id);
            if (existing == null) {
                resp.sendRedirect(req.getContextPath() + "/resources?error="
                        + ControllerHelper.encodeParam("Resource not found."));
                return;
            }
            if (!ControllerHelper.canManageResource(loggedUser, existing)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "You are not authorized to delete this resource.");
                return;
            }

            resourceDAO.deleteResource(id);
            resp.sendRedirect(req.getContextPath() + "/resources?success="
                    + ControllerHelper.encodeParam("Resource '" + existing.getName() + "' deleted successfully."));
        } catch (SQLException e) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam("Unable to delete resource due to a database error."));
        }
    }
}
