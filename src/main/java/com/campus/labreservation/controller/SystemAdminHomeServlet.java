package com.campus.labreservation.controller;

import com.campus.labreservation.dao.AdminConfigDAO;
import com.campus.labreservation.dao.ReservationDAO;
import com.campus.labreservation.dao.ResourceDAO;
import com.campus.labreservation.dao.UserDAO;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * System Administrator Dashboard servlet: loads system-wide user, resource, reservation,
 * faculty, and department metrics.
 */
@WebServlet("/admin/home")
public class SystemAdminHomeServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();
    private final ResourceDAO resourceDAO = new ResourceDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final AdminConfigDAO adminConfigDAO = new AdminConfigDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            int totalUsers = userDAO.countAll();
            int blockedUsers = userDAO.countBlocked();
            int totalResources = resourceDAO.countAll();
            int facultiesCount = adminConfigDAO.findAllFaculties().size();
            int departmentsCount = adminConfigDAO.findAllDepartments().size();

            Map<String, Integer> rawStats = reservationDAO.getReservationSummaryStats(null, null);
            Map<String, Object> stats = new LinkedHashMap<>();
            if (rawStats != null) {
                stats.putAll(rawStats);
                if (rawStats.containsKey("total")) {
                    stats.put("TOTAL", rawStats.get("total"));
                }
            }

            req.setAttribute("totalUsers", totalUsers);
            req.setAttribute("blockedUsers", blockedUsers);
            req.setAttribute("totalResources", totalResources);
            req.setAttribute("facultiesCount", facultiesCount);
            req.setAttribute("departmentsCount", departmentsCount);
            req.setAttribute("stats", stats);
            req.setAttribute("reservationStats", stats);
        } catch (SQLException e) {
            req.setAttribute("totalUsers", 0);
            req.setAttribute("blockedUsers", 0);
            req.setAttribute("totalResources", 0);
            req.setAttribute("facultiesCount", 0);
            req.setAttribute("departmentsCount", 0);
            req.setAttribute("stats", Collections.emptyMap());
            req.setAttribute("reservationStats", Collections.emptyMap());
            req.setAttribute("error", "Unable to load system metrics.");
        }

        req.getRequestDispatcher("/views/admin-home.jsp").forward(req, resp);
    }
}
