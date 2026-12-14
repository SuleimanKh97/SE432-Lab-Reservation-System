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
import java.util.Map;

/**
 * Displays utilization statistics, reservation history, and maintenance history for a managed resource.
 */
@WebServlet("/resources/history")
public class ResourceHistoryServlet extends HttpServlet {

    private final ResourceDAO resourceDAO = new ResourceDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final MaintenanceDAO maintenanceDAO = new MaintenanceDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        Integer id = ValidationUtil.parseIntOrNull(req.getParameter("id"));
        if (id == null || id <= 0) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam("Invalid resource ID."));
            return;
        }

        try {
            Resource resource = resourceDAO.findById(id);
            if (resource == null) {
                resp.sendRedirect(req.getContextPath() + "/resources?error="
                        + ControllerHelper.encodeParam("Resource not found."));
                return;
            }
            if (!ControllerHelper.canManageResource(loggedUser, resource)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "You are not authorized to view history for this resource.");
                return;
            }

            Map<String, Object> stats = resourceDAO.getResourceUtilizationStats(id);
            List<Reservation> reservations = reservationDAO.findByResourceId(id);
            List<MaintenanceSchedule> maintenanceSchedules = maintenanceDAO.findByResourceId(id);

            req.setAttribute("resource", resource);
            req.setAttribute("stats", stats);
            req.setAttribute("reservations", reservations);
            req.setAttribute("maintenanceSchedules", maintenanceSchedules);
            req.getRequestDispatcher("/views/resource-history.jsp").forward(req, resp);
        } catch (SQLException e) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam("Unable to load resource history."));
        }
    }
}
