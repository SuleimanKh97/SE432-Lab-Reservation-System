package com.campus.labreservation.controller;

import com.campus.labreservation.dao.MaintenanceDAO;
import com.campus.labreservation.dao.ReservationDAO;
import com.campus.labreservation.dao.ResourceDAO;
import com.campus.labreservation.model.MaintenanceSchedule;
import com.campus.labreservation.model.Reservation;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.User;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Lab Administrator Dashboard servlet: loads managed resources, pending reservation requests,
 * reservation statistics, and upcoming maintenance schedules.
 */
@WebServlet("/lab-admin/home")
public class LabAdminHomeServlet extends HttpServlet {

    private final ResourceDAO resourceDAO = new ResourceDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final MaintenanceDAO maintenanceDAO = new MaintenanceDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = ControllerHelper.getLoggedUser(req);
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        try {
            List<Resource> resources = resourceDAO.findByLabAdminOrDepartment(user.getId(), user.getDepartment());
            List<Reservation> managedReservations = reservationDAO.findForLabAdmin(user.getId(), user.getDepartment());
            List<Reservation> pendingReservations = managedReservations.stream()
                    .filter(r -> Reservation.STATUS_PENDING_APPROVAL.equalsIgnoreCase(r.getStatus()))
                    .collect(Collectors.toList());
            List<MaintenanceSchedule> maintenanceList = maintenanceDAO.findForLabAdmin(user.getId(), user.getDepartment());
            Map<String, Integer> rawStats = reservationDAO.getReservationSummaryStats(user.getId(), user.getDepartment());

            Map<String, Object> stats = new LinkedHashMap<>();
            if (rawStats != null) {
                stats.putAll(rawStats);
            }

            req.setAttribute("resources", resources);
            req.setAttribute("pendingReservations", pendingReservations);
            req.setAttribute("maintenanceList", maintenanceList);
            req.setAttribute("stats", stats);
        } catch (SQLException e) {
            req.setAttribute("resources", Collections.emptyList());
            req.setAttribute("pendingReservations", Collections.emptyList());
            req.setAttribute("maintenanceList", Collections.emptyList());
            req.setAttribute("stats", Collections.emptyMap());
            req.setAttribute("error", "Unable to load lab administrator dashboard data.");
        }

        req.getRequestDispatcher("/views/lab-admin-home.jsp").forward(req, resp);
    }
}
