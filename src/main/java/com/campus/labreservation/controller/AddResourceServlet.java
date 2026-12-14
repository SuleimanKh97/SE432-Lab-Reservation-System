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
import java.util.HashMap;
import java.util.Map;

/**
 * Allows Lab Administrators and System Administrators to create new resources
 * using the Factory Method pattern ({@link ResourceFactory}) with optional image upload (max 5MB).
 */
@WebServlet("/resources/add")
@MultipartConfig(
        maxFileSize = 5242880,      // 5 MB
        maxRequestSize = 6291456    // 6 MB
)
public class AddResourceServlet extends HttpServlet {

    private final ResourceDAO resourceDAO = new ResourceDAO();
    private final AdminConfigDAO adminConfigDAO = new AdminConfigDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        loadFormMetadata(req);
        req.getRequestDispatcher("/views/add-resource.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User loggedUser = ControllerHelper.getLoggedUser(req);
        if (loggedUser == null || !loggedUser.isAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Only administrators may add resources.");
            return;
        }

        try {
            Map<String, String> params = collectResourceParams(req);

            String name = params.get("name");
            String resourceType = params.get("resourceType");
            String availabilityStatus = params.get("availabilityStatus");
            String faculty = params.get("faculty");
            String department = params.get("department");
            String location = params.get("location");

            if (!ValidationUtil.isNotBlank(name)) {
                forwardWithError(req, resp, "Resource name is required.");
                return;
            }
            if (!ValidationUtil.isValidResourceType(resourceType)) {
                forwardWithError(req, resp, "Please select a valid resource type.");
                return;
            }
            if (ValidationUtil.isNotBlank(availabilityStatus)
                    && !ValidationUtil.isValidResourceStatus(availabilityStatus)) {
                forwardWithError(req, resp, "Invalid availability status.");
                return;
            }
            if (!ValidationUtil.isNotBlank(faculty) || !ValidationUtil.isNotBlank(department)) {
                forwardWithError(req, resp, "Faculty and department are required.");
                return;
            }
            if (!ValidationUtil.isNotBlank(location)) {
                forwardWithError(req, resp, "Location is required.");
                return;
            }

            // Handle optional image upload (5MB max, validated via magic bytes & extension)
            Part imagePart = req.getPart("imageFile");
            if (imagePart != null && imagePart.getSize() > 0) {
                Path uploadDir = ControllerHelper.resolveUploadDir(getServletContext());
                String savedFileName = ImageUploadUtil.validateAndSave(imagePart, uploadDir);
                if (savedFileName != null) {
                    params.put("imagePath", savedFileName);
                }
            }

            if (loggedUser.isLabAdmin()) {
                params.put("managedByLabAdminId", String.valueOf(loggedUser.getId()));
            }

            ResourceFactory factory = ResourceFactory.getFactory(resourceType);
            Resource resource = factory.createResource(params);
            resourceDAO.createResource(resource);

            resp.sendRedirect(req.getContextPath() + "/resources?success="
                    + ControllerHelper.encodeParam("Resource '" + resource.getName() + "' added successfully."));
        } catch (IllegalStateException e) {
            forwardWithError(req, resp, "Uploaded image exceeds the maximum allowed size of 5MB.");
        } catch (IllegalArgumentException e) {
            forwardWithError(req, resp, e.getMessage());
        } catch (SQLException e) {
            forwardWithError(req, resp, "Failed to save resource due to a database error.");
        }
    }

    static Map<String, String> collectResourceParams(HttpServletRequest req) {
        Map<String, String> params = new HashMap<>();
        String[] keys = {
                "id", "name", "description", "resourceType", "category", "faculty", "department",
                "location", "capacity", "availabilityStatus", "operatingHours", "managedByLabAdminId",
                // Laboratory
                "labNumber", "labSupervisor", "availableWorkstations", "supportedActivities",
                // Computer Workstation
                "computerSpecs", "installedSoftware", "operatingSystem",
                // Scientific Equipment
                "equipmentModel", "serialNumber", "usageInstructions", "requiredTraining",
                // Meeting Room
                "roomNumber", "seatingCapacity", "availableFacilities"
        };
        for (String key : keys) {
            String value = req.getParameter(key);
            if (value != null) {
                params.put(key, value.trim());
            }
        }
        // Checkbox omission means false; explicitly populate so ResourceFactory doesn't default to true
        String studentAccessibleParam = req.getParameter("studentAccessible");
        params.put("studentAccessible", studentAccessibleParam != null ? studentAccessibleParam.trim() : "false");
        return params;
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

    private void forwardWithError(HttpServletRequest req, HttpServletResponse resp, String error)
            throws ServletException, IOException {
        loadFormMetadata(req);
        req.setAttribute("error", error);
        req.getRequestDispatcher("/views/add-resource.jsp").forward(req, resp);
    }
}
