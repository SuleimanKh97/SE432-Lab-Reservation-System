<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.campus.labreservation.model.User" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%
    User navUser = (User) session.getAttribute("loggedUser");
    String navRole = (String) session.getAttribute("userRole");
    if (navRole == null && navUser != null) {
        navRole = navUser.getRole();
    }
    String navCtx = request.getContextPath();
    String navUri = request.getRequestURI();
    String navActive = (String) request.getAttribute("activeNav");
    if (navActive == null) navActive = "";

    boolean isLabAdmin = User.ROLE_LAB_ADMIN.equals(navRole);
    boolean isSysAdmin = User.ROLE_SYSTEM_ADMIN.equals(navRole);
    boolean isAdmin = isLabAdmin || isSysAdmin;

    String roleBadgeClass = "badge-role-student";
    String roleLabel = "Student";
    if (User.ROLE_FACULTY.equals(navRole)) {
        roleBadgeClass = "badge-role-faculty";
        roleLabel = "Faculty";
    } else if (isLabAdmin) {
        roleBadgeClass = "badge-role-lab-admin";
        roleLabel = "Lab Admin";
    } else if (isSysAdmin) {
        roleBadgeClass = "badge-role-system-admin";
        roleLabel = "System Admin";
    }

    boolean homeActive = "home".equals(navActive) || navUri.endsWith("-home.jsp");
    boolean resourcesActive = "resources".equals(navActive) || navUri.contains("/resources");
    boolean myResActive = "my-reservations".equals(navActive) || navUri.endsWith("my-reservations.jsp");
    boolean manageResActive = "manage-reservations".equals(navActive) || navUri.endsWith("manage-reservations.jsp");
    boolean maintActive = "maintenance".equals(navActive) || navUri.endsWith("maintenance.jsp");
    boolean usersActive = "admin-users".equals(navActive) || navUri.contains("user");
    boolean settingsActive = "admin-settings".equals(navActive) || navUri.endsWith("admin-settings.jsp");
    boolean profileActive = "profile".equals(navActive) || navUri.endsWith("profile.jsp");
%>
<nav class="navbar" aria-label="Primary Navigation">
    <div class="navbar-inner">
        <a href="<%= navCtx %>/home" class="navbar-brand">
            <span class="brand-mark"><img src="<%= navCtx %>/images/logo.svg?v=2" alt="UniLab Reserve logo" class="brand-mark-logo" width="36" height="36"></span>
            <span class="brand-stack">
                <span>UniLab Reserve</span>
                <span class="brand-sub">University Facilities</span>
            </span>
        </a>

        <button type="button" id="navbarToggle" class="navbar-toggle"
                aria-label="Toggle navigation menu" aria-expanded="false" aria-controls="navbarMenu">Menu</button>

        <div id="navbarMenu" class="navbar-menu">
            <ul class="navbar-links">
                <li>
                    <a href="<%= navCtx %>/home"
                       class="<%= homeActive ? "active" : "" %>"<%= homeActive ? " aria-current=\"page\"" : "" %>>Dashboard</a>
                </li>
                <li>
                    <a href="<%= navCtx %>/resources"
                       class="<%= resourcesActive ? "active" : "" %>"<%= resourcesActive ? " aria-current=\"page\"" : "" %>>Resources</a>
                </li>
                <li>
                    <a href="<%= navCtx %>/reservations/my"
                       class="<%= myResActive ? "active" : "" %>"<%= myResActive ? " aria-current=\"page\"" : "" %>>My Reservations</a>
                </li>
                <% if (isAdmin) { %>
                <li>
                    <a href="<%= navCtx %>/reservations/manage"
                       class="<%= manageResActive ? "active" : "" %>"<%= manageResActive ? " aria-current=\"page\"" : "" %>>Approvals</a>
                </li>
                <li>
                    <a href="<%= navCtx %>/maintenance"
                       class="<%= maintActive ? "active" : "" %>"<%= maintActive ? " aria-current=\"page\"" : "" %>>Maintenance</a>
                </li>
                <% } %>
                <% if (isSysAdmin) { %>
                <li>
                    <a href="<%= navCtx %>/admin/users"
                       class="<%= usersActive ? "active" : "" %>"<%= usersActive ? " aria-current=\"page\"" : "" %>>Users</a>
                </li>
                <li>
                    <a href="<%= navCtx %>/admin/settings"
                       class="<%= settingsActive ? "active" : "" %>"<%= settingsActive ? " aria-current=\"page\"" : "" %>>Settings</a>
                </li>
                <% } %>
                <li>
                    <a href="<%= navCtx %>/profile"
                       class="<%= profileActive ? "active" : "" %>"<%= profileActive ? " aria-current=\"page\"" : "" %>>Profile</a>
                </li>
            </ul>

            <% if (navUser != null) { %>
            <div class="navbar-user">
                <span class="user-pill" title="<%= ValidationUtil.escapeHtml(navUser.getFullName()) %>">
                    <span><%= ValidationUtil.escapeHtml(navUser.getFullName()) %></span>
                    <span class="badge <%= roleBadgeClass %>"><%= roleLabel %></span>
                </span>
                <a href="<%= navCtx %>/logout" class="nav-logout">Sign out</a>
            </div>
            <% } %>
        </div>
    </div>
</nav>
