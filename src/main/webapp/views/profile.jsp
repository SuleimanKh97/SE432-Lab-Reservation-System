<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.campus.labreservation.model.User" %>
<%@ page import="com.campus.labreservation.model.Faculty" %>
<%@ page import="com.campus.labreservation.model.Department" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%
    String ctx = request.getContextPath();
    User user = (User) session.getAttribute("loggedUser");
    if (user == null) {
        response.sendRedirect(ctx + "/login");
        return;
    }
    request.setAttribute("activeNav", "profile");

    @SuppressWarnings("unchecked")
    List<Faculty> faculties = (List<Faculty>) request.getAttribute("faculties");
    @SuppressWarnings("unchecked")
    List<Department> departments = (List<Department>) request.getAttribute("departments");
    String success = (String) request.getAttribute("success");
    String error = (String) request.getAttribute("error");

    String curFac = user.getFaculty() != null ? user.getFaculty() : "";
    String curDept = user.getDepartment() != null ? user.getDepartment() : "";
    String roleDisplay = user.getRole() != null ? user.getRole().replace('_', ' ') : "";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My profile — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>My profile</h1>
            <p>Manage your academic affiliation, university ID, and account password.</p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/home" class="btn btn-secondary">Back to dashboard</a>
        </div>
    </div>
</div>

<div class="container container-narrow">
    <% if (success != null && !success.trim().isEmpty()) { %>
        <div class="alert alert-success"><%= ValidationUtil.escapeHtml(success) %></div>
    <% } %>
    <% if (error != null && !error.trim().isEmpty()) { %>
        <div class="alert alert-error"><%= ValidationUtil.escapeHtml(error) %></div>
    <% } %>

    <div class="card">
        <div class="card-header">
            <h2>Account information</h2>
            <span class="badge badge-active"><%= ValidationUtil.escapeHtml(roleDisplay) %></span>
        </div>
        <div class="card-body">
            <form action="<%= ctx %>/profile" method="post">
                <div class="form-grid-2">
                    <div class="form-group">
                        <label for="fullName">Full Name <span class="required-star">*</span></label>
                        <input type="text" id="fullName" name="fullName"
                               value="<%= ValidationUtil.escapeHtml(user.getFullName()) %>" required>
                    </div>

                    <div class="form-group">
                        <label for="email">University Email</label>
                        <input type="email" id="email" value="<%= ValidationUtil.escapeHtml(user.getEmail()) %>" disabled>
                        <div class="form-hint">Contact a System Admin to change your email address.</div>
                    </div>

                    <div class="form-group">
                        <label for="universityId">University ID <span class="required-star">*</span></label>
                        <input type="text" id="universityId" name="universityId"
                               value="<%= ValidationUtil.escapeHtml(user.getUniversityId()) %>" required>
                    </div>

                    <div class="form-group">
                        <label for="accountRole">Role</label>
                        <input type="text" id="accountRole" value="<%= ValidationUtil.escapeHtml(roleDisplay) %>" disabled>
                    </div>

                    <div class="form-group">
                        <label for="profFaculty">Faculty</label>
                        <% if (faculties != null && !faculties.isEmpty()) { %>
                        <select id="profFaculty" name="faculty" data-dept-target="profDepartment">
                            <option value="">Select faculty</option>
                            <% for (Faculty f : faculties) { %>
                                <option value="<%= ValidationUtil.escapeHtml(f.getName()) %>"
                                        <%= f.getName().equals(curFac) ? "selected" : "" %>>
                                    <%= ValidationUtil.escapeHtml(f.getName()) %>
                                </option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="profFaculty" name="faculty" value="<%= ValidationUtil.escapeHtml(curFac) %>">
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="profDepartment">Department</label>
                        <% if (departments != null && !departments.isEmpty()) { %>
                        <select id="profDepartment" name="department">
                            <option value="">Select department</option>
                            <% for (Department d : departments) {
                                String dfac = d.getFacultyName() != null ? d.getFacultyName() : ""; %>
                                <option value="<%= ValidationUtil.escapeHtml(d.getName()) %>"
                                        data-faculty="<%= ValidationUtil.escapeHtml(dfac) %>"
                                        <%= d.getName().equals(curDept) ? "selected" : "" %>>
                                    <%= ValidationUtil.escapeHtml(d.getName()) %>
                                </option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="profDepartment" name="department" value="<%= ValidationUtil.escapeHtml(curDept) %>">
                        <% } %>
                    </div>
                </div>

                <hr class="section-divider">

                <h3>Change password (optional)</h3>
                <p class="form-hint mb-md">Leave these fields blank if you do not want to update your password.</p>

                <div class="form-grid-2">
                    <div class="form-group">
                        <label for="currentPassword">Current Password</label>
                        <input type="password" id="currentPassword" name="currentPassword" autocomplete="current-password">
                    </div>

                    <div class="form-group">
                        <label for="newPassword">New Password</label>
                        <input type="password" id="newPassword" name="newPassword" minlength="6"
                               placeholder="Minimum 6 characters" autocomplete="new-password">
                    </div>
                </div>

                <div class="form-actions-end">
                    <a href="<%= ctx %>/home" class="btn btn-secondary">Cancel</a>
                    <button type="submit" class="btn btn-primary">Save profile</button>
                </div>
            </form>
        </div>
    </div>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
