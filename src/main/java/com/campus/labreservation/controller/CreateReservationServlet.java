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
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * Handles creation of new resource reservations using atomic transactional conflict prevention.
 */
@WebServlet("/reservations/create")
public class CreateReservationServlet extends HttpServlet {

    private final ResourceDAO resourceDAO = new ResourceDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        Integer resourceId = ValidationUtil.parseIntOrNull(req.getParameter("resourceId"));
        if (resourceId == null || resourceId <= 0) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam("Invalid resource selected."));
            return;
        }

        String dateStr = ControllerHelper.trimParam(req, "reservationDate");
        String startStr = ControllerHelper.trimParam(req, "startTime");
        String endStr = ControllerHelper.trimParam(req, "endTime");
        String purpose = ControllerHelper.trimParam(req, "purpose");

        if (!ValidationUtil.isNotBlank(dateStr)
                || !ValidationUtil.isNotBlank(startStr)
                || !ValidationUtil.isNotBlank(endStr)) {
            redirectWithError(req, resp, resourceId, "Reservation date, start time, and end time are required.");
            return;
        }
        if (!ValidationUtil.isNotBlank(purpose)) {
            redirectWithError(req, resp, resourceId, "Please state the purpose of your reservation.");
            return;
        }

        LocalDate reservationDate;
        LocalTime startTime;
        LocalTime endTime;
        try {
            reservationDate = LocalDate.parse(dateStr);
            startTime = LocalTime.parse(startStr);
            endTime = LocalTime.parse(endStr);
        } catch (DateTimeParseException e) {
            redirectWithError(req, resp, resourceId, "Invalid date or time format.");
            return;
        }

        if (reservationDate.isBefore(LocalDate.now())) {
            redirectWithError(req, resp, resourceId, "Reservation date cannot be in the past.");
            return;
        }
        if (!ValidationUtil.isValidTimeRange(startTime, endTime)) {
            redirectWithError(req, resp, resourceId, "End time must be strictly after start time.");
            return;
        }

        try {
            Resource resource = resourceDAO.findById(resourceId);
            if (resource == null) {
                resp.sendRedirect(req.getContextPath() + "/resources?error="
                        + ControllerHelper.encodeParam("Selected resource does not exist."));
                return;
            }
            if (!ControllerHelper.isStudentAllowedToAccess(loggedUser, resource)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Students are not authorized to reserve this resource.");
                return;
            }

            Reservation reservation = new Reservation();
            reservation.setUserId(loggedUser.getId());
            reservation.setResourceId(resourceId);
            reservation.setReservationDate(reservationDate);
            reservation.setStartTime(startTime);
            reservation.setEndTime(endTime);
            reservation.setPurpose(purpose);

            reservationDAO.createReservationAtomic(reservation);
            resp.sendRedirect(req.getContextPath() + "/reservations/my?success=submitted");
        } catch (IllegalStateException | IllegalArgumentException e) {
            redirectWithError(req, resp, resourceId, e.getMessage());
        } catch (SQLException e) {
            redirectWithError(req, resp, resourceId, "Could not submit reservation due to a database error.");
        }
    }

    private void redirectWithError(HttpServletRequest req, HttpServletResponse resp, int resourceId, String message)
            throws IOException {
        resp.sendRedirect(req.getContextPath() + "/resources/detail?id=" + resourceId
                + "&error=" + ControllerHelper.encodeParam(message));
    }
}
