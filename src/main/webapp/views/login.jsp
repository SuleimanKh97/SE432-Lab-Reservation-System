<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%
    if (session != null && session.getAttribute("loggedUser") != null) {
        response.sendRedirect(request.getContextPath() + "/home");
        return;
    }
    String ctx = request.getContextPath();
    String error = (String) request.getAttribute("error");
    if (error == null) error = request.getParameter("error");
    String registered = request.getParameter("registered");
    String logout = request.getParameter("logout");
    String success = (String) request.getAttribute("success");
    String emailVal = request.getParameter("email") != null ? request.getParameter("email") : "";
    request.setAttribute("metaTitle", "Sign In — SE432 Lab & Equipment Reservation System");
    request.setAttribute("metaDescription", "Sign in with your university account to reserve laboratories, GPU workstations, scientific equipment, and research meeting rooms.");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Sign in — UniLab Reserve</title>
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
            <div class="auth-aside-folio">01</div>
            <h2>University laboratory and equipment access</h2>
            <p>
                Sign in with your university email and password to browse authorized resources,
                submit reservations, and track administrator approvals.
            </p>
        </div>
        <div class="auth-aside-meta">
            <span>Students and Faculty: Search and reserve campus resources</span>
            <span>Lab Admins: Manage availability, approvals, and maintenance schedules</span>
            <span>System Admins: Manage users, faculties, departments, and settings</span>
        </div>
    </aside>

    <main class="auth-main">
        <div class="auth-card">
            <h1>Sign in</h1>
            <p class="auth-subtitle">Enter your university email and password to continue.</p>

            <% if (error != null && !error.trim().isEmpty()) { %>
                <div class="alert alert-error"><%= ValidationUtil.escapeHtml(error) %></div>
            <% } %>

            <% if ("true".equals(registered)) { %>
                <div class="alert alert-success">Registration complete. Sign in with your university email and password.</div>
            <% } %>

            <% if ("true".equals(logout)) { %>
                <div class="alert alert-info">You have been signed out.</div>
            <% } %>

            <% if (success != null && !success.trim().isEmpty()) { %>
                <div class="alert alert-success"><%= ValidationUtil.escapeHtml(success) %></div>
            <% } %>

            <form action="<%= ctx %>/login" method="post">
                <div class="form-group">
                    <label for="loginEmail">University Email</label>
                    <input type="email" id="loginEmail" name="email" value="<%= ValidationUtil.escapeHtml(emailVal) %>"
                           placeholder="name@uni.edu" required autocomplete="email">
                </div>

                <div class="form-group">
                    <label for="loginPassword">Password</label>
                    <input type="password" id="loginPassword" name="password" placeholder="Enter password"
                           required autocomplete="current-password">
                </div>

                <button type="submit" class="btn btn-primary btn-lg w-full mt-sm">Sign in</button>
            </form>

            <div class="auth-footer">
                New student or faculty member? <a href="<%= ctx %>/register">Create account</a>
            </div>

            <div class="demo-box">
                <div class="demo-box-title">
                    <span>Sample Accounts</span>
                    <span class="mono">Password123!</span>
                </div>
                <div class="demo-grid">
                    <button type="button" class="demo-btn" onclick="fillDemoAccount('student@uni.edu','Password123!')">
                        Student
                        <span>student@uni.edu</span>
                    </button>
                    <button type="button" class="demo-btn" onclick="fillDemoAccount('faculty@uni.edu','Password123!')">
                        Faculty
                        <span>faculty@uni.edu</span>
                    </button>
                    <button type="button" class="demo-btn" onclick="fillDemoAccount('labadmin@uni.edu','Password123!')">
                        Lab Admin
                        <span>labadmin@uni.edu</span>
                    </button>
                    <button type="button" class="demo-btn" onclick="fillDemoAccount('admin@uni.edu','Password123!')">
                        System Admin
                        <span>admin@uni.edu</span>
                    </button>
                </div>
            </div>
        </div>
    </main>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
