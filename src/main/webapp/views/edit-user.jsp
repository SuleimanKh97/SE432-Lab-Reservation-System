<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="com.campus.labreservation.model.*" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%!
    private String esc(String s) {
        return s == null ? "" : ValidationUtil.escapeHtml(s);
    }
%>
<%
    String ctx = request.getContextPath();
    request.setAttribute("activeNav", "admin-users");

    User editUser = (User) request.getAttribute("editUser");
    if (editUser == null) editUser = (User) request.getAttribute("user");
    if (editUser == null) {
        response.sendRedirect(ctx + "/admin/users");
        return;
    }

    @SuppressWarnings("unchecked")
    List<Faculty> faculties = (List<Faculty>) request.getAttribute("faculties");
    @SuppressWarnings("unchecked")
    List<Department> departments = (List<Department>) request.getAttribute("departments");
    String error = (String) request.getAttribute("error");

    String curFac = editUser.getFaculty() != null ? editUser.getFaculty() : "";
    String curDept = editUser.getDepartment() != null ? editUser.getDepartment() : "";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Edit user — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>Edit user: <%= esc(editUser.getFullName()) %></h1>
            <p>Modify user profile details, institutional role, affiliation, and account access status.</p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/admin/users" class="btn btn-secondary">&larr; Back to users</a>
        </div>
    </div>
</div>

<div class="container container-narrow">
    <% if (error != null && !error.trim().isEmpty()) { %>
        <div class="alert alert-error"><%= esc(error) %></div>
    <% } %>

    <div class="card">
        <div class="card-header">
            <h2>User account details</h2>
            <span class="mono cell-sub">User ID #<%= editUser.getId() %></span>
        </div>
        <div class="card-body">
            <form action="<%= ctx %>/admin/users/edit" method="post">
                <input type="hidden" name="id" value="<%= editUser.getId() %>">

                <div class="form-grid-2">
                    <div class="form-group">
                        <label for="fullName">Full name <span class="required-star">*</span></label>
                        <input type="text" id="fullName" name="fullName" value="<%= esc(editUser.getFullName()) %>" required>
                    </div>

                    <div class="form-group">
                        <label for="universityId">University ID <span class="required-star">*</span></label>
                        <input type="text" id="universityId" name="universityId" value="<%= esc(editUser.getUniversityId()) %>" required>
                    </div>

                    <div class="form-group">
                        <label for="email">Email address <span class="required-star">*</span></label>
                        <input type="email" id="email" name="email" value="<%= esc(editUser.getEmail()) %>" required>
                    </div>

                    <div class="form-group">
                        <label for="role">Role <span class="required-star">*</span></label>
                        <select id="role" name="role" required>
                            <option value="STUDENT" <%= User.ROLE_STUDENT.equals(editUser.getRole()) ? "selected" : "" %>>Student</option>
                            <option value="FACULTY" <%= User.ROLE_FACULTY.equals(editUser.getRole()) ? "selected" : "" %>>Faculty</option>
                            <option value="LAB_ADMIN" <%= User.ROLE_LAB_ADMIN.equals(editUser.getRole()) ? "selected" : "" %>>Lab Admin</option>
                            <option value="SYSTEM_ADMIN" <%= User.ROLE_SYSTEM_ADMIN.equals(editUser.getRole()) ? "selected" : "" %>>System Admin</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="euFaculty">Faculty</label>
                        <% if (faculties != null && !faculties.isEmpty()) { %>
                        <select id="euFaculty" name="faculty" data-dept-target="euDept">
                            <option value="">-- Select faculty --</option>
                            <% for (Faculty f : faculties) { %>
                                <option value="<%= esc(f.getName()) %>" <%= f.getName().equals(curFac) ? "selected" : "" %>><%= esc(f.getName()) %></option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="euFaculty" name="faculty" value="<%= esc(curFac) %>">
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="euDept">Department</label>
                        <% if (departments != null && !departments.isEmpty()) { %>
                        <select id="euDept" name="department">
                            <option value="">-- Select department --</option>
                            <% for (Department d : departments) {
                                String dfac = d.getFacultyName() != null ? d.getFacultyName() : ""; %>
                                <option value="<%= esc(d.getName()) %>" data-faculty="<%= esc(dfac) %>"
                                        <%= d.getName().equals(curDept) ? "selected" : "" %>>
                                    <%= esc(d.getName()) %>
                                </option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="euDept" name="department" value="<%= esc(curDept) %>">
                        <% } %>
                    </div>
                </div>

                <div class="form-group mt-md">
                    <label>Account access status</label>
                    <label class="checkbox-row">
                        <span class="uiverse-switch">
                            <input type="checkbox" name="blocked" value="true" <%= editUser.isBlocked() ? "checked" : "" %>>
                            <span class="uiverse-slider"></span>
                        </span>
                        <span>Block this user account (prevents login and invalidates active session)</span>
                    </label>
                </div>

                <div class="form-actions-end">
                    <a href="<%= ctx %>/admin/users" class="btn btn-secondary">Cancel</a>
                    <button type="submit" class="btn btn-primary">Save user changes</button>
                </div>
            </form>
        </div>
    </div>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
