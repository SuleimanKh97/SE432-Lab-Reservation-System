package com.campus.labreservation.controller;

import com.campus.labreservation.dao.ReservationDAO;
import com.campus.labreservation.model.Reservation;
import com.campus.labreservation.model.ReservationApprovalHistory;
import com.campus.labreservation.model.User;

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

/**
 * Displays the authenticated user's reservation history and audit trail.
 */
@WebServlet("/reservations/my")
public class MyReservationsServlet extends HttpServlet {

    private final ReservationDAO reservationDAO = new ReservationDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        try {
            List<Reservation> reservations = reservationDAO.findByUserId(loggedUser.getId());
            Map<Integer, List<ReservationApprovalHistory>> historyMap = new HashMap<>();
            for (Reservation r : reservations) {
                historyMap.put(r.getId(), reservationDAO.findApprovalHistory(r.getId()));
            }

            req.setAttribute("reservations", reservations);
            req.setAttribute("historyMap", historyMap);
        } catch (SQLException e) {
            req.setAttribute("reservations", Collections.emptyList());
            req.setAttribute("historyMap", Collections.emptyMap());
            req.setAttribute("error", "Unable to load your reservations due to a database error.");
        }

        req.getRequestDispatcher("/views/my-reservations.jsp").forward(req, resp);
    }
}
