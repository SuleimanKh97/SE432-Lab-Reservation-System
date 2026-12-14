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
 * Updates the availability status of a resource (AVAILABLE, UNAVAILABLE, UNDER_MAINTENANCE, INACTIVE).
 */
@WebServlet("/resources/status")
public class ResourceStatusServlet extends HttpServlet {

    private final ResourceDAO resourceDAO = new ResourceDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        Integer id = ValidationUtil.parseIntOrNull(req.getParameter("id"));
        String status = ControllerHelper.trimParam(req, "availabilityStatus");
        if (!ValidationUtil.isNotBlank(status)) {
            status = ControllerHelper.trimParam(req, "status");
        }

        if (id == null || id <= 0) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam("Invalid resource ID."));
            return;
        }
        if (!ValidationUtil.isValidResourceStatus(status)) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam("Invalid availability status."));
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
                        "You are not authorized to update the status of this resource.");
                return;
            }

            resourceDAO.updateAvailabilityStatus(id, status.toUpperCase());
            resp.sendRedirect(req.getContextPath() + "/resources?success="
                    + ControllerHelper.encodeParam("Status for '" + existing.getName()
                    + "' updated to " + status.toUpperCase().replace('_', ' ') + "."));
        } catch (IllegalArgumentException e) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam(e.getMessage()));
        } catch (SQLException e) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam("Unable to update resource status due to a database error."));
        }
    }
}
