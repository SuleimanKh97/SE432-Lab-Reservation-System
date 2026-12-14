package com.campus.labreservation.controller;

import com.campus.labreservation.dao.MaintenanceDAO;
import com.campus.labreservation.dao.ResourceDAO;
import com.campus.labreservation.model.MaintenanceSchedule;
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
import java.util.Collections;
import java.util.List;

/**
 * Manages resource maintenance schedules (create, update status, delete) for Lab Admins and System Admins.
 */
@WebServlet("/maintenance")
public class MaintenanceServlet extends HttpServlet {

    private final MaintenanceDAO maintenanceDAO = new MaintenanceDAO();
    private final ResourceDAO resourceDAO = new ResourceDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null || !loggedUser.isAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Only administrators can manage maintenance.");
            return;
        }

        try {
            List<Resource> resources = loggedUser.isSystemAdmin()
                    ? resourceDAO.findAll()
                    : resourceDAO.findByLabAdminOrDepartment(loggedUser.getId(), loggedUser.getDepartment());

            List<MaintenanceSchedule> maintenanceList = loggedUser.isSystemAdmin()
                    ? maintenanceDAO.findAll()
                    : maintenanceDAO.findForLabAdmin(loggedUser.getId(), loggedUser.getDepartment());

            req.setAttribute("resources", resources);
            req.setAttribute("maintenanceList", maintenanceList);
        } catch (SQLException e) {
            req.setAttribute("resources", Collections.emptyList());
            req.setAttribute("maintenanceList", Collections.emptyList());
            req.setAttribute("error", "Unable to load maintenance schedules.");
        }

        req.getRequestDispatcher("/views/maintenance.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null || !loggedUser.isAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Only administrators can manage maintenance.");
            return;
        }

        String action = ControllerHelper.trimParam(req, "action");
        if (!ValidationUtil.isNotBlank(action)) {
            redirectError(req, resp, "Missing maintenance action.");
            return;
        }

        try {
            if ("create".equalsIgnoreCase(action)) {
                handleCreate(req, resp, loggedUser);
            } else if ("status".equalsIgnoreCase(action)) {
                handleUpdateStatus(req, resp, loggedUser);
            } else if ("delete".equalsIgnoreCase(action)) {
                handleDelete(req, resp, loggedUser);
            } else {
                redirectError(req, resp, "Unsupported maintenance action: " + action);
            }
        } catch (IllegalArgumentException e) {
            redirectError(req, resp, e.getMessage());
        } catch (SQLException e) {
            redirectError(req, resp, "Maintenance operation failed due to a database error.");
        }
    }

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp, User loggedUser)
            throws IOException, SQLException {
        Integer resourceId = ValidationUtil.parseIntOrNull(req.getParameter("resourceId"));
        String dateStr = ControllerHelper.trimParam(req, "maintenanceDate");
        String startStr = ControllerHelper.trimParam(req, "startTime");
        String endStr = ControllerHelper.trimParam(req, "endTime");
        String reason = ControllerHelper.trimParam(req, "reason");

        if (resourceId == null || resourceId <= 0) {
            redirectError(req, resp, "Please select a valid resource.");
            return;
        }
        if (!ValidationUtil.isNotBlank(dateStr) || !ValidationUtil.isNotBlank(startStr)
                || !ValidationUtil.isNotBlank(endStr) || !ValidationUtil.isNotBlank(reason)) {
            redirectError(req, resp, "Date, start time, end time, and reason are all required.");
            return;
        }

        LocalDate date;
        LocalTime start;
        LocalTime end;
        try {
            date = LocalDate.parse(dateStr);
            start = LocalTime.parse(startStr);
            end = LocalTime.parse(endStr);
        } catch (DateTimeParseException e) {
            redirectError(req, resp, "Invalid maintenance date or time format.");
            return;
        }

        if (!ValidationUtil.isValidTimeRange(start, end)) {
            redirectError(req, resp, "Maintenance end time must be strictly after start time.");
            return;
        }

        Resource resource = resourceDAO.findById(resourceId);
        if (resource == null) {
            redirectError(req, resp, "Selected resource not found.");
            return;
        }
        if (!ControllerHelper.canManageResource(loggedUser, resource)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "You are not authorized to schedule maintenance for this resource.");
            return;
        }

        MaintenanceSchedule schedule = new MaintenanceSchedule();
        schedule.setResourceId(resourceId);
        schedule.setScheduledBy(loggedUser.getId());
        schedule.setMaintenanceDate(date);
        schedule.setStartTime(start);
        schedule.setEndTime(end);
        schedule.setReason(reason);
        schedule.setStatus(MaintenanceSchedule.STATUS_SCHEDULED);

        maintenanceDAO.createSchedule(schedule);
        redirectSuccess(req, resp, "Maintenance window scheduled for '" + resource.getName() + "'.");
    }

    private void handleUpdateStatus(HttpServletRequest req, HttpServletResponse resp, User loggedUser)
            throws IOException, SQLException {
        Integer id = ValidationUtil.parseIntOrNull(req.getParameter("id"));
        String status = ControllerHelper.trimParam(req, "status");
        if (id == null || id <= 0 || !ValidationUtil.isValidMaintenanceStatus(status)) {
            redirectError(req, resp, "Invalid maintenance schedule ID or status.");
            return;
        }

        MaintenanceSchedule existing = maintenanceDAO.findById(id);
        if (existing == null) {
            redirectError(req, resp, "Maintenance schedule not found.");
            return;
        }

        Resource resource = resourceDAO.findById(existing.getResourceId());
        if (!ControllerHelper.canManageResource(loggedUser, resource)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "You are not authorized to update this maintenance schedule.");
            return;
        }

        maintenanceDAO.updateStatus(id, status.toUpperCase());
        redirectSuccess(req, resp, "Maintenance schedule status updated.");
    }

    private void handleDelete(HttpServletRequest req, HttpServletResponse resp, User loggedUser)
            throws IOException, SQLException {
        Integer id = ValidationUtil.parseIntOrNull(req.getParameter("id"));
        if (id == null || id <= 0) {
            redirectError(req, resp, "Invalid maintenance schedule ID.");
            return;
        }

        MaintenanceSchedule existing = maintenanceDAO.findById(id);
        if (existing == null) {
            redirectError(req, resp, "Maintenance schedule not found.");
            return;
        }

        Resource resource = resourceDAO.findById(existing.getResourceId());
        if (!ControllerHelper.canManageResource(loggedUser, resource)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "You are not authorized to delete this maintenance schedule.");
            return;
        }

        maintenanceDAO.deleteSchedule(id);
        redirectSuccess(req, resp, "Maintenance schedule deleted.");
    }

    private void redirectSuccess(HttpServletRequest req, HttpServletResponse resp, String msg) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/maintenance?success=" + ControllerHelper.encodeParam(msg));
    }

    private void redirectError(HttpServletRequest req, HttpServletResponse resp, String msg) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/maintenance?error=" + ControllerHelper.encodeParam(msg));
    }
}
