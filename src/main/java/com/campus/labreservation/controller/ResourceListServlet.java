package com.campus.labreservation.controller;

import com.campus.labreservation.dao.AdminConfigDAO;
import com.campus.labreservation.dao.ReservationDAO;
import com.campus.labreservation.dao.ResourceDAO;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.strategy.ResourceSearchContext;
import com.campus.labreservation.strategy.ResourceSearchCriteria;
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
import java.util.Set;

/**
 * Displays and filters the university resource catalog using the Strategy Pattern
 * ({@link ResourceSearchContext} and {@link ResourceSearchCriteria}).
 */
@WebServlet("/resources")
public class ResourceListServlet extends HttpServlet {

    private final ResourceDAO resourceDAO = new ResourceDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final AdminConfigDAO adminConfigDAO = new AdminConfigDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String userRole = ControllerHelper.getUserRole(req);

        ResourceSearchCriteria criteria = new ResourceSearchCriteria();
        criteria.setUserRole(userRole);
        criteria.setName(ControllerHelper.trimParam(req, "name"));
        criteria.setResourceType(ControllerHelper.trimParam(req, "resourceType"));
        criteria.setFaculty(ControllerHelper.trimParam(req, "faculty"));
        criteria.setDepartment(ControllerHelper.trimParam(req, "department"));
        criteria.setLocation(ControllerHelper.trimParam(req, "location"));
        criteria.setAvailabilityStatus(ControllerHelper.trimParam(req, "availabilityStatus"));
        criteria.setEquipmentSpecs(ControllerHelper.trimParam(req, "equipmentSpecs"));
        criteria.setCategory(ControllerHelper.trimParam(req, "category"));

        Integer minCapacity = ValidationUtil.parseIntOrNull(req.getParameter("minCapacity"));
        if (minCapacity != null && minCapacity > 0) {
            criteria.setMinCapacity(minCapacity);
        }

        String dateStr = ControllerHelper.trimParam(req, "date");
        String startStr = ControllerHelper.trimParam(req, "startTime");
        String endStr = ControllerHelper.trimParam(req, "endTime");

        boolean dateTimeValid = true;
        try {
            if (ValidationUtil.isNotBlank(dateStr)) {
                criteria.setDate(LocalDate.parse(dateStr));
            }
            if (ValidationUtil.isNotBlank(startStr)) {
                criteria.setStartTime(LocalTime.parse(startStr));
            }
            if (ValidationUtil.isNotBlank(endStr)) {
                criteria.setEndTime(LocalTime.parse(endStr));
            }
            if (criteria.getStartTime() != null && criteria.getEndTime() != null
                    && !ValidationUtil.isValidTimeRange(criteria.getStartTime(), criteria.getEndTime())) {
                dateTimeValid = false;
                req.setAttribute("error", "End time must be strictly after start time.");
            }
        } catch (DateTimeParseException e) {
            dateTimeValid = false;
            req.setAttribute("error", "Invalid date or time format in search filter.");
        }

        try {
            if (dateTimeValid
                    && criteria.getDate() != null
                    && criteria.getStartTime() != null
                    && criteria.getEndTime() != null) {
                Set<Integer> unavailableIds = reservationDAO.findUnavailableResourceIdsForSlot(
                        criteria.getDate(), criteria.getStartTime(), criteria.getEndTime());
                criteria.setUnavailableResourceIds(unavailableIds);
            }

            List<Resource> allResources = resourceDAO.findAll();
            ResourceSearchContext searchContext = ResourceSearchContext.buildDefaultCombinedContext(criteria);
            List<Resource> filteredResources = searchContext.executeSearch(allResources, criteria);

            req.setAttribute("resources", filteredResources);
            req.setAttribute("criteria", criteria);
            req.setAttribute("faculties", adminConfigDAO.findAllFaculties());
            req.setAttribute("departments", adminConfigDAO.findAllDepartments());
            req.setAttribute("categories", adminConfigDAO.findAllCategories());
        } catch (SQLException e) {
            req.setAttribute("resources", Collections.emptyList());
            req.setAttribute("criteria", criteria);
            req.setAttribute("faculties", Collections.emptyList());
            req.setAttribute("departments", Collections.emptyList());
            req.setAttribute("categories", Collections.emptyList());
            req.setAttribute("error", "Unable to load resources due to a database error.");
        }

        req.getRequestDispatcher("/views/resources.jsp").forward(req, resp);
    }
}
