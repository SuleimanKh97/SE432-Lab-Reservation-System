package com.campus.labreservation.controller;

import com.campus.labreservation.dao.ReservationDAO;
import com.campus.labreservation.dao.ResourceDAO;
import com.campus.labreservation.model.Reservation;
import com.campus.labreservation.model.ReservationApprovalHistory;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Displays reservations managed by the current Lab Administrator or all reservations for System Administrator,
 * supporting optional status and resource filters.
 */
@WebServlet("/reservations/manage")
public class ManageReservationsServlet extends HttpServlet {

    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final ResourceDAO resourceDAO = new ResourceDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null || !loggedUser.isAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Only administrators can manage reservations.");
            return;
        }

        String statusFilter = ControllerHelper.trimParam(req, "status");
        Integer resourceIdFilter = ValidationUtil.parseIntOrNull(req.getParameter("resourceId"));

        try {
            List<Resource> resources = loggedUser.isSystemAdmin()
                    ? resourceDAO.findAll()
                    : resourceDAO.findByLabAdminOrDepartment(loggedUser.getId(), loggedUser.getDepartment());

            List<Reservation> reservations = loggedUser.isSystemAdmin()
                    ? reservationDAO.findAll()
                    : reservationDAO.findForLabAdmin(loggedUser.getId(), loggedUser.getDepartment());

            if (ValidationUtil.isNotBlank(statusFilter)) {
                String normalizedStatus = statusFilter.toUpperCase();
                reservations = reservations.stream()
                        .filter(r -> normalizedStatus.equalsIgnoreCase(r.getStatus()))
                        .collect(Collectors.toList());
            }
            if (resourceIdFilter != null && resourceIdFilter > 0) {
                int targetResId = resourceIdFilter;
                reservations = reservations.stream()
                        .filter(r -> r.getResourceId() == targetResId)
                        .collect(Collectors.toList());
            }

            Map<Integer, List<ReservationApprovalHistory>> historyMap = new HashMap<>();
            for (Reservation r : reservations) {
                historyMap.put(r.getId(), reservationDAO.findApprovalHistory(r.getId()));
            }

            req.setAttribute("resources", resources);
            req.setAttribute("reservations", reservations);
            req.setAttribute("historyMap", historyMap);
        } catch (SQLException e) {
            req.setAttribute("resources", Collections.emptyList());
            req.setAttribute("reservations", Collections.emptyList());
            req.setAttribute("historyMap", Collections.emptyMap());
            req.setAttribute("error", "Unable to load reservations due to a database error.");
        }

        req.getRequestDispatcher("/views/manage-reservations.jsp").forward(req, resp);
    }
}
