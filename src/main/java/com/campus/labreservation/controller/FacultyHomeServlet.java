package com.campus.labreservation.controller;

import com.campus.labreservation.dao.ReservationDAO;
import com.campus.labreservation.dao.ResourceDAO;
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
import java.util.List;
import java.util.stream.Collectors;

/**
 * Faculty Dashboard servlet: displays research & teaching reservations and available specialized resources.
 */
@WebServlet("/faculty/home")
public class FacultyHomeServlet extends HttpServlet {

    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final ResourceDAO resourceDAO = new ResourceDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = ControllerHelper.getLoggedUser(req);
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        try {
            List<Reservation> reservations = reservationDAO.findByUserId(user.getId());
            List<Resource> resources = resourceDAO.findAll().stream()
                    .filter(r -> !Resource.STATUS_INACTIVE.equalsIgnoreCase(r.getAvailabilityStatus()))
                    .collect(Collectors.toList());

            req.setAttribute("reservations", reservations);
            req.setAttribute("resources", resources);
        } catch (SQLException e) {
            req.setAttribute("reservations", Collections.emptyList());
            req.setAttribute("resources", Collections.emptyList());
            req.setAttribute("error", "Unable to load faculty dashboard data.");
        }

        req.getRequestDispatcher("/views/faculty-home.jsp").forward(req, resp);
    }
}
