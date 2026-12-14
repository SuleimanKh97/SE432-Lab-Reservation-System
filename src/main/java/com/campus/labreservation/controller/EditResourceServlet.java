package com.campus.labreservation.controller;

import com.campus.labreservation.dao.AdminConfigDAO;
import com.campus.labreservation.dao.ResourceDAO;
import com.campus.labreservation.factory.ResourceFactory;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.User;
import com.campus.labreservation.util.ImageUploadUtil;
import com.campus.labreservation.util.ValidationUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Collections;
import java.util.Map;

/**
 * Allows System Admins (any resource) and Lab Admins (assigned or department resources)
 * to edit resource details and optionally replace the resource image (max 5MB).
 */
@WebServlet("/resources/edit")
@MultipartConfig(
        maxFileSize = 5242880,      // 5 MB
        maxRequestSize = 6291456    // 6 MB
)
public class EditResourceServlet extends HttpServlet {

    private final ResourceDAO resourceDAO = new ResourceDAO();
    private final AdminConfigDAO adminConfigDAO = new AdminConfigDAO();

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
            Resource existing = resourceDAO.findById(id);
            if (existing == null) {
                resp.sendRedirect(req.getContextPath() + "/resources?error="
                        + ControllerHelper.encodeParam("Resource not found."));
                return;
            }
            if (!ControllerHelper.canManageResource(loggedUser, existing)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "You are not authorized to edit this resource.");
                return;
            }

            loadFormMetadata(req);
            req.setAttribute("resource", existing);
            req.getRequestDispatcher("/views/edit-resource.jsp").forward(req, resp);
        } catch (SQLException e) {
            resp.sendRedirect(req.getContextPath() + "/resources?error="
                    + ControllerHelper.encodeParam("Unable to load resource for editing."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null || !loggedUser.isAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Only administrators may edit resources.");
            return;
        }

        Resource existing = null;
        try {
            Integer id = ValidationUtil.parseIntOrNull(req.getParameter("id"));
            if (id == null || id <= 0) {
                resp.sendRedirect(req.getContextPath() + "/resources?error="
                        + ControllerHelper.encodeParam("Invalid resource ID."));
                return;
            }

            existing = resourceDAO.findById(id);
            if (existing == null) {
                resp.sendRedirect(req.getContextPath() + "/resources?error="
                        + ControllerHelper.encodeParam("Resource not found."));
                return;
            }
            if (!ControllerHelper.canManageResource(loggedUser, existing)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "You are not authorized to edit this resource.");
                return;
            }

            Map<String, String> params = AddResourceServlet.collectResourceParams(req);
            params.put("id", String.valueOf(existing.getId()));

            String name = params.get("name");
            String resourceType = params.get("resourceType");
            String availabilityStatus = params.get("availabilityStatus");
            String faculty = params.get("faculty");
            String department = params.get("department");
            String location = params.get("location");

            if (!ValidationUtil.isNotBlank(name)) {
                forwardWithError(req, resp, existing, "Resource name is required.");
                return;
            }
            if (!ValidationUtil.isValidResourceType(resourceType)) {
                forwardWithError(req, resp, existing, "Please select a valid resource type.");
                return;
            }
            if (ValidationUtil.isNotBlank(availabilityStatus)
                    && !ValidationUtil.isValidResourceStatus(availabilityStatus)) {
                forwardWithError(req, resp, existing, "Invalid availability status.");
                return;
            }
            if (!ValidationUtil.isNotBlank(faculty) || !ValidationUtil.isNotBlank(department)) {
                forwardWithError(req, resp, existing, "Faculty and department are required.");
                return;
            }
            if (!ValidationUtil.isNotBlank(location)) {
                forwardWithError(req, resp, existing, "Location is required.");
                return;
            }

            // Preserve existing image unless a new valid image is uploaded
            String imagePath = existing.getImagePath();
            Part imagePart = req.getPart("imageFile");
            if (imagePart != null && imagePart.getSize() > 0) {
                Path uploadDir = ControllerHelper.resolveUploadDir(getServletContext());
                String savedFileName = ImageUploadUtil.validateAndSave(imagePart, uploadDir);
                if (savedFileName != null) {
                    imagePath = savedFileName;
                }
            }
            if (imagePath != null) {
                params.put("imagePath", imagePath);
            }

            if (existing.getManagedByLabAdminId() != null) {
                params.put("managedByLabAdminId", String.valueOf(existing.getManagedByLabAdminId()));
            } else if (loggedUser.isLabAdmin()) {
                params.put("managedByLabAdminId", String.valueOf(loggedUser.getId()));
            }

            Resource updated = ResourceFactory.getFactory(resourceType).createResource(params);
            updated.setId(existing.getId());
            resourceDAO.updateResource(updated);

            resp.sendRedirect(req.getContextPath() + "/resources?success="
                    + ControllerHelper.encodeParam("Resource '" + updated.getName() + "' updated successfully."));
        } catch (IllegalStateException e) {
            forwardWithError(req, resp, existing, "Uploaded image exceeds the maximum allowed size of 5MB.");
        } catch (IllegalArgumentException e) {
            forwardWithError(req, resp, existing, e.getMessage());
        } catch (SQLException e) {
            forwardWithError(req, resp, existing, "Failed to update resource due to a database error.");
        }
    }

    private void loadFormMetadata(HttpServletRequest req) {
        try {
            req.setAttribute("faculties", adminConfigDAO.findAllFaculties());
            req.setAttribute("departments", adminConfigDAO.findAllDepartments());
            req.setAttribute("categories", adminConfigDAO.findAllCategories());
        } catch (SQLException e) {
            req.setAttribute("faculties", Collections.emptyList());
            req.setAttribute("departments", Collections.emptyList());
            req.setAttribute("categories", Collections.emptyList());
        }
    }

    private void forwardWithError(HttpServletRequest req, HttpServletResponse resp, Resource resource, String error)
            throws ServletException, IOException {
        if (resource == null) {
            resp.sendRedirect(req.getContextPath() + "/resources?error=" + ControllerHelper.encodeParam(error));
            return;
        }
        loadFormMetadata(req);
        req.setAttribute("resource", resource);
        req.setAttribute("error", error);
        req.getRequestDispatcher("/views/edit-resource.jsp").forward(req, resp);
    }
}
