package com.campus.labreservation.controller;

import com.campus.labreservation.dao.ReservationDAO;
import com.campus.labreservation.dao.ResourceDAO;
import com.campus.labreservation.model.Reservation;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.User;
import com.campus.labreservation.strategy.ResourceSearchContext;
import com.campus.labreservation.strategy.ResourceSearchCriteria;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

/**
 * Student Dashboard servlet: displays student's reservations and student-authorized resources.
 */
@WebServlet("/student/home")
public class StudentHomeServlet extends HttpServlet {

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
            List<Resource> allResources = resourceDAO.findAll();

            // Enforce Student authorization via Strategy Pattern Context
            ResourceSearchCriteria criteria = new ResourceSearchCriteria();
            criteria.setUserRole(User.ROLE_STUDENT);
            ResourceSearchContext searchContext = ResourceSearchContext.buildDefaultCombinedContext(criteria);
            List<Resource> authorizedResources = searchContext.executeSearch(allResources, criteria);

            req.setAttribute("reservations", reservations);
            req.setAttribute("resources", authorizedResources);
        } catch (SQLException e) {
            req.setAttribute("reservations", Collections.emptyList());
            req.setAttribute("resources", Collections.emptyList());
            req.setAttribute("error", "Unable to load dashboard data from the database.");
        }

        req.getRequestDispatcher("/views/student-home.jsp").forward(req, resp);
    }
}
