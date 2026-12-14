package com.campus.labreservation.controller;

import com.campus.labreservation.dao.AdminConfigDAO;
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

/**
 * System Administrator configuration servlet for managing faculties, departments,
 * resource categories, and institution-wide system settings.
 */
@WebServlet("/admin/settings")
public class AdminSettingsServlet extends HttpServlet {

    private final AdminConfigDAO adminConfigDAO = new AdminConfigDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            req.setAttribute("faculties", adminConfigDAO.findAllFaculties());
            req.setAttribute("departments", adminConfigDAO.findAllDepartments());
            req.setAttribute("categories", adminConfigDAO.findAllCategories());
            req.setAttribute("settings", adminConfigDAO.findAllSettings());
        } catch (SQLException e) {
            req.setAttribute("faculties", Collections.emptyList());
            req.setAttribute("departments", Collections.emptyList());
            req.setAttribute("categories", Collections.emptyList());
            req.setAttribute("settings", Collections.emptyList());
            req.setAttribute("error", "Unable to load system configuration.");
        }
        req.getRequestDispatcher("/views/admin-settings.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null || !loggedUser.isSystemAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "System Administrator role required.");
            return;
        }

        String action = ControllerHelper.trimParam(req, "action");
        if (!ValidationUtil.isNotBlank(action)) {
            redirectError(req, resp, "Missing settings action.");
            return;
        }

        try {
            switch (action) {
                case "addFaculty": {
                    String name = ControllerHelper.trimParam(req, "name");
                    if (!ValidationUtil.isNotBlank(name)) {
                        redirectError(req, resp, "Faculty name is required.");
                        return;
                    }
                    adminConfigDAO.addFaculty(name);
                    redirectSuccess(req, resp, "Faculty '" + name + "' added.");
                    break;
                }
                case "deleteFaculty": {
                    Integer id = ValidationUtil.parseIntOrNull(req.getParameter("id"));
                    if (id == null || id <= 0) {
                        redirectError(req, resp, "Invalid faculty ID.");
                        return;
                    }
                    adminConfigDAO.deleteFaculty(id);
                    redirectSuccess(req, resp, "Faculty deleted.");
                    break;
                }
                case "addDepartment": {
                    Integer facultyId = ValidationUtil.parseIntOrNull(req.getParameter("facultyId"));
                    String name = ControllerHelper.trimParam(req, "name");
                    if (facultyId == null || facultyId <= 0 || !ValidationUtil.isNotBlank(name)) {
                        redirectError(req, resp, "Parent faculty and department name are required.");
                        return;
                    }
                    adminConfigDAO.addDepartment(facultyId, name);
                    redirectSuccess(req, resp, "Department '" + name + "' added.");
                    break;
                }
                case "deleteDepartment": {
                    Integer id = ValidationUtil.parseIntOrNull(req.getParameter("id"));
                    if (id == null || id <= 0) {
                        redirectError(req, resp, "Invalid department ID.");
                        return;
                    }
                    adminConfigDAO.deleteDepartment(id);
                    redirectSuccess(req, resp, "Department deleted.");
                    break;
                }
                case "addCategory": {
                    String name = ControllerHelper.trimParam(req, "name");
                    String description = ControllerHelper.trimParam(req, "description");
                    if (!ValidationUtil.isNotBlank(name)) {
                        redirectError(req, resp, "Category name is required.");
                        return;
                    }
                    adminConfigDAO.addCategory(name, description);
                    redirectSuccess(req, resp, "Resource category '" + name + "' added.");
                    break;
                }
                case "deleteCategory": {
                    Integer id = ValidationUtil.parseIntOrNull(req.getParameter("id"));
                    if (id == null || id <= 0) {
                        redirectError(req, resp, "Invalid category ID.");
                        return;
                    }
                    adminConfigDAO.deleteCategory(id);
                    redirectSuccess(req, resp, "Resource category deleted.");
                    break;
                }
                case "saveSetting": {
                    String key = ControllerHelper.trimParam(req, "settingKey");
                    String value = ControllerHelper.trimParam(req, "settingValue");
                    String description = ControllerHelper.trimParam(req, "description");
                    if (!ValidationUtil.isNotBlank(key) || !ValidationUtil.isNotBlank(value)) {
                        redirectError(req, resp, "Setting key and value are required.");
                        return;
                    }
                    adminConfigDAO.upsertSetting(key, value, description);
                    redirectSuccess(req, resp, "System setting '" + key + "' saved.");
                    break;
                }
                default:
                    redirectError(req, resp, "Unsupported settings action: " + action);
                    break;
            }
        } catch (IllegalArgumentException e) {
            redirectError(req, resp, e.getMessage());
        } catch (SQLException e) {
            redirectError(req, resp, "Operation failed: duplicate entry or database constraint violation.");
        }
    }

    private void redirectSuccess(HttpServletRequest req, HttpServletResponse resp, String msg) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/admin/settings?success=" + ControllerHelper.encodeParam(msg));
    }

    private void redirectError(HttpServletRequest req, HttpServletResponse resp, String msg) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/admin/settings?error=" + ControllerHelper.encodeParam(msg));
    }
}
