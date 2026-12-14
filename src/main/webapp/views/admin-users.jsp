<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="com.campus.labreservation.model.User" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%!
    private String roleBadge(String r) {
        if (User.ROLE_SYSTEM_ADMIN.equals(r)) return "badge-role-system-admin";
        if (User.ROLE_LAB_ADMIN.equals(r)) return "badge-role-lab-admin";
        if (User.ROLE_FACULTY.equals(r)) return "badge-role-faculty";
        return "badge-role-student";
    }
    private String formatLabel(String s) {
        return s == null ? "" : s.replace('_', ' ');
    }
%>
<%
    String ctx = request.getContextPath();
    User currentUser = (User) session.getAttribute("loggedUser");
    request.setAttribute("activeNav", "admin-users");

    @SuppressWarnings("unchecked")
    List<User> users = (List<User>) request.getAttribute("users");
    if (users == null) users = Collections.emptyList();

    String success = (String) request.getAttribute("success");
    if (success == null) success = request.getParameter("success");
    String error = (String) request.getAttribute("error");
    if (error == null) error = request.getParameter("error");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>User management — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>User account management</h1>
            <p>View registered users, assign institutional roles, edit profiles, and block or unblock accounts.</p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/admin/home" class="btn btn-secondary">&larr; Admin dashboard</a>
            <a href="<%= ctx %>/admin/settings" class="btn btn-primary">System settings</a>
        </div>
    </div>
</div>

<div class="container">
    <% if (success != null && !success.trim().isEmpty()) { %>
        <div class="alert alert-success"><%= ValidationUtil.escapeHtml(success) %></div>
    <% } %>
    <% if (error != null && !error.trim().isEmpty()) { %>
        <div class="alert alert-error"><%= ValidationUtil.escapeHtml(error) %></div>
    <% } %>

    <div class="card">
        <div class="card-header">
            <h2>Registered users (<%= users.size() %>)</h2>
        </div>
        <div class="table-scroll">
            <% if (users.isEmpty()) { %>
                <div class="empty-state">
                    <h3>No registered users found</h3>
                    <p>User accounts will appear here after registration.</p>
                </div>
            <% } else { %>
            <table class="responsive-table">
                <thead>
                    <tr>
                        <th>Full Name &amp; ID</th>
                        <th>Email</th>
                        <th>Faculty / Department</th>
                        <th>Role</th>
                        <th>Status</th>
                        <th>Quick Role Assignment</th>
                        <th>Actions</th>
                    </tr>
                </thead>
                <tbody>
                <% for (User u : users) {
                    boolean isSelf = currentUser != null && currentUser.getId() == u.getId();
                %>
                    <tr>
                        <td>
                            <div class="badge-row">
                                <strong><%= ValidationUtil.escapeHtml(u.getFullName()) %></strong>
                                <% if (isSelf) { %><span class="badge badge-scheduled">You</span><% } %>
                            </div>
                            <div class="cell-sub mono"><%= ValidationUtil.escapeHtml(u.getUniversityId()) %></div>
                        </td>
                        <td><%= ValidationUtil.escapeHtml(u.getEmail()) %></td>
                        <td>
                            <%= ValidationUtil.escapeHtml(u.getFaculty() != null ? u.getFaculty() : "—") %>
                            <div class="cell-sub"><%= ValidationUtil.escapeHtml(u.getDepartment() != null ? u.getDepartment() : "") %></div>
                        </td>
                        <td><span class="badge <%= roleBadge(u.getRole()) %>"><%= formatLabel(u.getRole()) %></span></td>
                        <td>
                            <% if (u.isBlocked()) { %>
                                <span class="badge badge-blocked">BLOCKED</span>
                            <% } else { %>
                                <span class="badge badge-active">ACTIVE</span>
                            <% } %>
                        </td>
                        <td>
                            <% if (!isSelf) { %>
                            <form action="<%= ctx %>/admin/users" method="post" class="inline-form-compact">
                                <input type="hidden" name="action" value="role">
                                <input type="hidden" name="userId" value="<%= u.getId() %>">
                                <select name="role" aria-label="Change role">
                                    <option value="STUDENT" <%= User.ROLE_STUDENT.equals(u.getRole()) ? "selected" : "" %>>Student</option>
                                    <option value="FACULTY" <%= User.ROLE_FACULTY.equals(u.getRole()) ? "selected" : "" %>>Faculty</option>
                                    <option value="LAB_ADMIN" <%= User.ROLE_LAB_ADMIN.equals(u.getRole()) ? "selected" : "" %>>Lab Admin</option>
                                    <option value="SYSTEM_ADMIN" <%= User.ROLE_SYSTEM_ADMIN.equals(u.getRole()) ? "selected" : "" %>>System Admin</option>
                                </select>
                                <button type="submit" class="btn btn-sm btn-secondary">Apply role</button>
                            </form>
                            <% } else { %>
                                <span class="cell-sub">Current System Admin</span>
                            <% } %>
                        </td>
                        <td>
                            <div class="action-group">
                                <a href="<%= ctx %>/admin/users/edit?id=<%= u.getId() %>" class="btn btn-sm btn-primary">Edit</a>
                                <% if (!isSelf) { %>
                                    <form action="<%= ctx %>/admin/users" method="post" class="inline-form-inline">
                                        <input type="hidden" name="userId" value="<%= u.getId() %>">
                                        <input type="hidden" name="action" value="<%= u.isBlocked() ? "unblock" : "block" %>">
                                        <button type="submit" class="btn btn-sm <%= u.isBlocked() ? "btn-success" : "btn-warning" %>">
                                            <%= u.isBlocked() ? "Unblock" : "Block" %>
                                        </button>
                                    </form>
                                    <form action="<%= ctx %>/admin/users" method="post" class="inline-form-inline"
                                          onsubmit="return confirm('Permanently delete user <%= ValidationUtil.escapeHtml(u.getEmail()) %>?');">
                                        <input type="hidden" name="userId" value="<%= u.getId() %>">
                                        <input type="hidden" name="action" value="delete">
                                        <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                                    </form>
                                <% } %>
                            </div>
                        </td>
                    </tr>
                <% } %>
                </tbody>
            </table>
            <% } %>
        </div>
    </div>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
