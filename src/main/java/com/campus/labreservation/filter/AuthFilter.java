package com.campus.labreservation.filter;

import com.campus.labreservation.dao.UserDAO;
import com.campus.labreservation.model.User;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Central authentication and role-based access control (RBAC) filter.
 * Enforces session authentication, blocked-account rejection, and strict role boundaries.
 */
@WebFilter("/*")
public class AuthFilter implements Filter {

    private static final Set<String> ADMIN_ONLY_RESOURCE_PATHS = new HashSet<>(Arrays.asList(
            "/resources/add",
            "/resources/edit",
            "/resources/delete",
            "/resources/status",
            "/resources/history",
            "/reservations/manage",
            "/reservations/action",
            "/maintenance"
    ));

    private final UserDAO userDAO;

    public AuthFilter() {
        this(new UserDAO());
    }

    public AuthFilter(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // No initialization required
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        req.setCharacterEncoding(StandardCharsets.UTF_8.name());

        String ctx = req.getContextPath();
        String uri = req.getRequestURI();
        String path = (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx))
                ? uri.substring(ctx.length())
                : uri;

        if (!isBinaryStaticPath(path)) {
            res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        }

        if (isPublicPath(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        User loggedUser = (session != null) ? (User) session.getAttribute("loggedUser") : null;
        String userRole = (session != null) ? (String) session.getAttribute("userRole") : null;

        if (loggedUser == null || userRole == null || userRole.trim().isEmpty()) {
            res.sendRedirect(ctx + "/login");
            return;
        }

        // Re-verify account existence, blocked status, and current role against the database
        User freshUser = refreshUserIfAvailable(loggedUser);
        if (freshUser == null) {
            session.invalidate();
            String msg = URLEncoder.encode("Your account is no longer active. Please sign in again.", "UTF-8");
            res.sendRedirect(ctx + "/login?error=" + msg);
            return;
        }
        if (freshUser.isBlocked()) {
            session.invalidate();
            String msg = URLEncoder.encode("Your account has been blocked by a System Administrator.", "UTF-8");
            res.sendRedirect(ctx + "/login?error=" + msg);
            return;
        }

        // Keep session user and role synchronized if admin updated them
        if (freshUser != loggedUser) {
            session.setAttribute("loggedUser", freshUser);
            session.setAttribute("userRole", freshUser.getRole());
            userRole = freshUser.getRole();
        }

        if (!isAuthorized(path, userRole)) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Access denied: your role (" + userRole + ") is not authorized to access " + path);
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // No cleanup required
    }

    /**
     * Checks whether the given application-relative path serves binary static assets
     * that must not receive a forced text character encoding header.
     */
    public static boolean isBinaryStaticPath(String path) {
        if (path == null) {
            return false;
        }
        if ("/favicon.ico".equals(path)) {
            return true;
        }
        if (path.startsWith("/images/")) {
            return !path.toLowerCase(Locale.ROOT).endsWith(".svg");
        }
        return path.startsWith("/uploads/");
    }

    /**
     * Checks whether the given application-relative path is publicly accessible without authentication.
     */
    public static boolean isPublicPath(String path) {
        if (path == null || path.isEmpty() || "/".equals(path) || "/index.jsp".equals(path)) {
            return true;
        }
        if ("/login".equals(path) || "/register".equals(path)) {
            return true;
        }
        if ("/favicon.svg".equals(path)
                || "/favicon.ico".equals(path)
                || "/site.webmanifest".equals(path)
                || "/robots.txt".equals(path)) {
            return true;
        }
        return path.startsWith("/css/")
                || path.startsWith("/js/")
                || path.startsWith("/images/")
                || path.startsWith("/uploads/");
    }

    /**
     * Checks whether an authenticated user with {@code userRole} is authorized to access {@code path}.
     */
    public static boolean isAuthorized(String path, String userRole) {
        if (path == null || userRole == null || userRole.trim().isEmpty()) {
            return false;
        }
        String role = userRole.trim().toUpperCase();

        if (path.equals("/student") || path.startsWith("/student/")) {
            return User.ROLE_STUDENT.equals(role);
        }
        if (path.equals("/faculty") || path.startsWith("/faculty/")) {
            return User.ROLE_FACULTY.equals(role);
        }
        if (path.equals("/lab-admin") || path.startsWith("/lab-admin/")) {
            return User.ROLE_LAB_ADMIN.equals(role);
        }
        if (path.equals("/admin") || path.startsWith("/admin/")) {
            return User.ROLE_SYSTEM_ADMIN.equals(role);
        }
        if (ADMIN_ONLY_RESOURCE_PATHS.contains(path) || path.startsWith("/maintenance/")) {
            return User.ROLE_LAB_ADMIN.equals(role) || User.ROLE_SYSTEM_ADMIN.equals(role);
        }
        return true;
    }

    private User refreshUserIfAvailable(User sessionUser) {
        if (userDAO == null || sessionUser.getId() <= 0) {
            return sessionUser;
        }
        try {
            return userDAO.findById(sessionUser.getId());
        } catch (SQLException e) {
            // If DB check fails transiently, fall back to the session snapshot
            return sessionUser;
        }
    }
}
