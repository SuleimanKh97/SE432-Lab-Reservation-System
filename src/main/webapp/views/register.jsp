<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.campus.labreservation.model.Faculty" %>
<%@ page import="com.campus.labreservation.model.Department" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%
    String ctx = request.getContextPath();
    String error = (String) request.getAttribute("error");
    @SuppressWarnings("unchecked")
    List<Faculty> faculties = (List<Faculty>) request.getAttribute("faculties");
    @SuppressWarnings("unchecked")
    List<Department> departments = (List<Department>) request.getAttribute("departments");

    String fullNameVal = request.getParameter("fullName") != null ? request.getParameter("fullName") : "";
    String emailVal = request.getParameter("email") != null ? request.getParameter("email") : "";
    String universityIdVal = request.getParameter("universityId") != null ? request.getParameter("universityId") : "";
    String facultyVal = request.getParameter("faculty") != null ? request.getParameter("faculty") : "";
    String departmentVal = request.getParameter("department") != null ? request.getParameter("department") : "";
    String roleVal = request.getParameter("role") != null ? request.getParameter("role") : "STUDENT";
    request.setAttribute("metaTitle", "Create Account — SE432 Lab & Equipment Reservation System");
    request.setAttribute("metaDescription", "Register as a student or faculty member to reserve university laboratories, GPU workstations, scientific equipment, and meeting rooms.");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Create account — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<div class="auth-wrapper">
    <aside class="auth-aside">
        <div>
            <a href="<%= ctx %>/" class="auth-brand">
                <span class="brand-mark"><img src="<%= ctx %>/images/logo.svg?v=2" alt="UniLab Reserve logo" class="brand-mark-logo" width="36" height="36"></span>
                <span class="brand-stack">
                    <span>UniLab Reserve</span>
                    <span class="brand-sub">University Facilities Registry</span>
                </span>
            </a>
            <div class="auth-aside-folio">02</div>
            <h2>Student and faculty registration</h2>
            <p>
                Create an account using your official university ID, institutional email, faculty,
                and department to request access to laboratories and shared equipment.
            </p>
        </div>
        <div class="auth-aside-meta">
            <span>Passwords are stored using salted PBKDF2-SHA256 hashing</span>
            <span>Lab Admin and System Admin roles are assigned by System Admins</span>
        </div>
    </aside>

    <main class="auth-main">
        <div class="auth-card auth-card-wide">
            <h1>Create account</h1>
            <p class="auth-subtitle">Register as a Student or Faculty member.</p>

            <% if (error != null && !error.trim().isEmpty()) { %>
                <div class="alert alert-error"><%= ValidationUtil.escapeHtml(error) %></div>
            <% } %>

            <form action="<%= ctx %>/register" method="post" data-validate-password>
                <div class="form-grid-2">
                    <div class="form-group">
                        <label for="fullName">Full Name <span class="required-star">*</span></label>
                        <input type="text" id="fullName" name="fullName" value="<%= ValidationUtil.escapeHtml(fullNameVal) %>"
                               placeholder="Full name" required>
                    </div>

                    <div class="form-group">
                        <label for="universityId">University ID <span class="required-star">*</span></label>
                        <input type="text" id="universityId" name="universityId" value="<%= ValidationUtil.escapeHtml(universityIdVal) %>"
                               placeholder="e.g. STU-2026-1001" required>
                    </div>

                    <div class="form-group">
                        <label for="email">University Email <span class="required-star">*</span></label>
                        <input type="email" id="email" name="email" value="<%= ValidationUtil.escapeHtml(emailVal) %>"
                               placeholder="name@uni.edu" required>
                    </div>

                    <div class="form-group">
                        <label for="role">Account Role <span class="required-star">*</span></label>
                        <select id="role" name="role" required>
                            <option value="STUDENT" <%= "STUDENT".equals(roleVal) ? "selected" : "" %>>Student</option>
                            <option value="FACULTY" <%= "FACULTY".equals(roleVal) ? "selected" : "" %>>Faculty</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="regFaculty">Faculty <span class="required-star">*</span></label>
                        <% if (faculties != null && !faculties.isEmpty()) { %>
                        <select id="regFaculty" name="faculty" data-dept-target="regDepartment" required>
                            <option value="">Select faculty</option>
                            <% for (Faculty f : faculties) {
                                String fname = f.getName(); %>
                                <option value="<%= ValidationUtil.escapeHtml(fname) %>" <%= fname.equals(facultyVal) ? "selected" : "" %>>
                                    <%= ValidationUtil.escapeHtml(fname) %>
                                </option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="regFaculty" name="faculty" value="<%= ValidationUtil.escapeHtml(facultyVal) %>"
                               placeholder="Faculty of Engineering" required>
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="regDepartment">Department <span class="required-star">*</span></label>
                        <% if (departments != null && !departments.isEmpty()) { %>
                        <select id="regDepartment" name="department" required>
                            <option value="">Select department</option>
                            <% for (Department d : departments) {
                                String dname = d.getName();
                                String dfac = d.getFacultyName() != null ? d.getFacultyName() : ""; %>
                                <option value="<%= ValidationUtil.escapeHtml(dname) %>"
                                        data-faculty="<%= ValidationUtil.escapeHtml(dfac) %>"
                                        <%= dname.equals(departmentVal) ? "selected" : "" %>>
                                    <%= ValidationUtil.escapeHtml(dname) %><% if (!dfac.isEmpty()) { %> (<%= ValidationUtil.escapeHtml(dfac) %>)<% } %>
                                </option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="regDepartment" name="department" value="<%= ValidationUtil.escapeHtml(departmentVal) %>"
                               placeholder="Computer Engineering" required>
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="password">Password <span class="required-star">*</span></label>
                        <input type="password" id="password" name="password" placeholder="Minimum 6 characters" minlength="6" required>
                    </div>

                    <div class="form-group">
                        <label for="confirmPassword">Confirm Password <span class="required-star">*</span></label>
                        <input type="password" id="confirmPassword" name="confirmPassword" placeholder="Re-enter password" minlength="6" required>
                    </div>
                </div>

                <div class="field-error hidden mt-sm" data-password-error></div>

                <button type="submit" class="btn btn-primary btn-lg w-full mt-lg">Create account</button>
            </form>

            <div class="auth-footer">
                Already have an account? <a href="<%= ctx %>/login">Sign in</a>
            </div>
        </div>
    </main>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
