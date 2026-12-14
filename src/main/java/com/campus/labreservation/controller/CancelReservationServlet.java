package com.campus.labreservation.controller;

import com.campus.labreservation.dao.ReservationDAO;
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
 * Cancels a reservation. Enforces ownership and before-start-time constraints for non-admin users.
 */
@WebServlet("/reservations/cancel")
public class CancelReservationServlet extends HttpServlet {

    private final ReservationDAO reservationDAO = new ReservationDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        Integer reservationId = ValidationUtil.parseIntOrNull(req.getParameter("reservationId"));
        if (reservationId == null) {
            reservationId = ValidationUtil.parseIntOrNull(req.getParameter("id"));
        }
        if (reservationId == null || reservationId <= 0) {
            resp.sendRedirect(req.getContextPath() + "/reservations/my?error="
                    + ControllerHelper.encodeParam("Invalid reservation ID."));
            return;
        }

        try {
            reservationDAO.cancelReservation(reservationId, loggedUser.getId(), loggedUser.isAdmin());
            resp.sendRedirect(req.getContextPath() + "/reservations/my?success=cancelled");
        } catch (SecurityException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (IllegalStateException | IllegalArgumentException e) {
            resp.sendRedirect(req.getContextPath() + "/reservations/my?error="
                    + ControllerHelper.encodeParam(e.getMessage()));
        } catch (SQLException e) {
            resp.sendRedirect(req.getContextPath() + "/reservations/my?error="
                    + ControllerHelper.encodeParam("Unable to cancel reservation due to a database error."));
        }
    }
}
