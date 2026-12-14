package com.campus.labreservation.controller;

import com.campus.labreservation.dao.UserDAO;
import com.campus.labreservation.model.User;
import com.campus.labreservation.util.PasswordUtil;
import com.campus.labreservation.util.ValidationUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Handles user login (GET renders login page, POST authenticates credentials and establishes HttpSession).
 */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession existing = req.getSession(false);
        if (existing != null && existing.getAttribute("loggedUser") != null) {
            resp.sendRedirect(req.getContextPath() + "/home");
            return;
        }
        req.getRequestDispatcher("/views/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = ControllerHelper.trimParam(req, "email");
        String password = req.getParameter("password");

        if (!ValidationUtil.isValidEmail(email) || !ValidationUtil.isNotBlank(password)) {
            req.setAttribute("error", "Please enter a valid university email and password.");
            req.getRequestDispatcher("/views/login.jsp").forward(req, resp);
            return;
        }

        try {
            User user = userDAO.findByEmail(email);
            if (user == null || !PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
                req.setAttribute("error", "Invalid email address or password.");
                req.getRequestDispatcher("/views/login.jsp").forward(req, resp);
                return;
            }

            if (user.isBlocked()) {
                req.setAttribute("error", "Your account has been blocked. Please contact the System Administrator.");
                req.getRequestDispatcher("/views/login.jsp").forward(req, resp);
                return;
            }

            // Invalidate any prior session to mitigate session fixation
            HttpSession oldSession = req.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }
            HttpSession session = req.getSession(true);
            session.setAttribute("loggedUser", user);
            session.setAttribute("userRole", user.getRole());

            resp.sendRedirect(req.getContextPath() + "/home");
        } catch (SQLException e) {
            System.err.println("[LoginServlet] Database error during login (SQLState=" + e.getSQLState()
                    + ", ErrorCode=" + e.getErrorCode() + "): " + e.getMessage());
            e.printStackTrace(System.err);
            req.setAttribute("error", "Unable to sign in right now due to a database error. Please try again.");
            req.getRequestDispatcher("/views/login.jsp").forward(req, resp);
        }
    }
}
