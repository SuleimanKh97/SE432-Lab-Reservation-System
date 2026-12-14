package com.campus.labreservation.controller;

import com.campus.labreservation.dao.MaintenanceDAO;
import com.campus.labreservation.dao.ReservationDAO;
import com.campus.labreservation.dao.ResourceDAO;
import com.campus.labreservation.model.MaintenanceSchedule;
import com.campus.labreservation.model.Reservation;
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
import java.util.List;

/**
 * Displays detailed specifications, upcoming busy slots, and maintenance windows for a resource,
 * enforcing Student authorization boundaries.
 */
@WebServlet("/resources/detail")
public class ResourceDetailServlet extends HttpServlet {

    private final ResourceDAO resourceDAO = new ResourceDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final MaintenanceDAO maintenanceDAO = new MaintenanceDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer resourceId = ValidationUtil.parseIntOrNull(req.getParameter("id"));
        if (resourceId == null || resourceId <= 0) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam("Invalid resource ID."));
            return;
        }

        User loggedUser = ControllerHelper.getLoggedUser(req);

        try {
            Resource resource = resourceDAO.findById(resourceId);
            if (resource == null) {
                resp.sendRedirect(req.getContextPath() + "/resources?error="
                        + ControllerHelper.encodeParam("Resource not found."));
                return;
            }

            if (!ControllerHelper.isStudentAllowedToAccess(loggedUser, resource)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "You are not authorized to view or reserve this resource.");
                return;
            }

            List<Reservation> resourceReservations = reservationDAO.findByResourceId(resourceId);
            List<MaintenanceSchedule> maintenanceSchedules = maintenanceDAO.findByResourceId(resourceId);

            req.setAttribute("resource", resource);
            req.setAttribute("resourceReservations", resourceReservations);
            req.setAttribute("maintenanceSchedules", maintenanceSchedules);
            req.getRequestDispatcher("/views/resource-detail.jsp").forward(req, resp);
        } catch (SQLException e) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam("Unable to load resource details."));
        }
    }
}
