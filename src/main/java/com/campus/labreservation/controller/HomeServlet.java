package com.campus.labreservation.controller;

import com.campus.labreservation.model.User;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Redirects authenticated users to their role-specific dashboard.
 */
@WebServlet("/home")
public class HomeServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String role = ControllerHelper.getUserRole(req);
        String ctx = req.getContextPath();

        if (User.ROLE_STUDENT.equals(role)) {
            resp.sendRedirect(ctx + "/student/home");
        } else if (User.ROLE_FACULTY.equals(role)) {
            resp.sendRedirect(ctx + "/faculty/home");
        } else if (User.ROLE_LAB_ADMIN.equals(role)) {
            resp.sendRedirect(ctx + "/lab-admin/home");
        } else if (User.ROLE_SYSTEM_ADMIN.equals(role)) {
            resp.sendRedirect(ctx + "/admin/home");
        } else {
            resp.sendRedirect(ctx + "/login");
        }
    }
}
