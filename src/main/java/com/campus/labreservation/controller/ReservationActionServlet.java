package com.campus.labreservation.controller;

import com.campus.labreservation.dao.ReservationDAO;
import com.campus.labreservation.dao.ResourceDAO;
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

/**
 * Processes administrative reservation workflow actions: APPROVE, REJECT, COMPLETE, and CANCEL.
 * Enforces Lab Admin resource scope while allowing System Admins full access.
 */
@WebServlet("/reservations/action")
public class ReservationActionServlet extends HttpServlet {

    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final ResourceDAO resourceDAO = new ResourceDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null || !loggedUser.isAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Only administrators can perform reservation actions.");
            return;
        }

        Integer reservationId = ValidationUtil.parseIntOrNull(req.getParameter("reservationId"));
        if (reservationId == null) {
            reservationId = ValidationUtil.parseIntOrNull(req.getParameter("id"));
        }
        String action = ControllerHelper.trimParam(req, "action");
        String reason = ControllerHelper.trimParam(req, "reason");
        String notes = ControllerHelper.trimParam(req, "notes");

        if (reservationId == null || reservationId <= 0 || !ValidationUtil.isNotBlank(action)) {
            redirectError(req, resp, "Invalid reservation action parameters.");
            return;
        }

        try {
            Reservation reservation = reservationDAO.findById(reservationId);
            if (reservation == null) {
                redirectError(req, resp, "Reservation not found.");
                return;
            }

            Resource resource = resourceDAO.findById(reservation.getResourceId());
            if (!ControllerHelper.canManageResource(loggedUser, resource)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "You are not authorized to manage reservations for this resource.");
                return;
            }

            String normalizedAction = action.toUpperCase();
            switch (normalizedAction) {
                case "APPROVE":
                    reservationDAO.approveReservationAtomic(reservationId, loggedUser.getId(),
                            ValidationUtil.isNotBlank(notes) ? notes : "Approved by administrator");
                    redirectSuccess(req, resp, "Reservation #" + reservationId + " approved successfully.");
                    break;
                case "REJECT":
                    if (!ValidationUtil.isNotBlank(reason)) {
                        redirectError(req, resp, "A rejection reason is required when rejecting a reservation.");
                        return;
                    }
                    reservationDAO.rejectReservation(reservationId, loggedUser.getId(), reason);
                    redirectSuccess(req, resp, "Reservation #" + reservationId + " rejected.");
                    break;
                case "COMPLETE":
                    reservationDAO.completeReservation(reservationId, loggedUser.getId());
                    redirectSuccess(req, resp, "Reservation #" + reservationId + " marked as completed.");
                    break;
                case "CANCEL":
                    reservationDAO.cancelReservation(reservationId, loggedUser.getId(), true);
                    redirectSuccess(req, resp, "Reservation #" + reservationId + " cancelled and slot released.");
                    break;
                default:
                    redirectError(req, resp, "Unsupported reservation action: " + action);
                    break;
            }
        } catch (IllegalStateException | IllegalArgumentException e) {
            redirectError(req, resp, e.getMessage());
        } catch (SQLException e) {
            redirectError(req, resp, "Failed to update reservation due to a database error.");
        }
    }

    private void redirectSuccess(HttpServletRequest req, HttpServletResponse resp, String msg) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/reservations/manage?success=" + ControllerHelper.encodeParam(msg));
    }

    private void redirectError(HttpServletRequest req, HttpServletResponse resp, String msg) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/reservations/manage?error=" + ControllerHelper.encodeParam(msg));
    }
}
