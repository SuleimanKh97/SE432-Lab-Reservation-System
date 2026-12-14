<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="com.campus.labreservation.model.*" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%!
    private int attrInt(HttpServletRequest req, String key) {
        Object v = req.getAttribute(key);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }
    private int mapInt(Map<String, ?> map, String key) {
        if (map == null || !map.containsKey(key) || map.get(key) == null) return 0;
        Object v = map.get(key);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }
%>
<%
    String ctx = request.getContextPath();
    User user = (User) session.getAttribute("loggedUser");
    request.setAttribute("activeNav", "home");

    int totalUsers = attrInt(request, "totalUsers");
    int blockedUsers = attrInt(request, "blockedUsers");
    int totalResources = attrInt(request, "totalResources");
    int facultiesCount = attrInt(request, "facultiesCount");
    int departmentsCount = attrInt(request, "departmentsCount");

    @SuppressWarnings("unchecked")
    Map<String, Object> stats = (Map<String, Object>) request.getAttribute("stats");
    if (stats == null) {
        @SuppressWarnings("unchecked")
        Map<String, Object> altStats = (Map<String, Object>) request.getAttribute("reservationStats");
        stats = altStats;
    }

    int pendingCount = mapInt(stats, Reservation.STATUS_PENDING_APPROVAL);
    int approvedCount = mapInt(stats, Reservation.STATUS_APPROVED);
    int completedCount = mapInt(stats, Reservation.STATUS_COMPLETED);
    int rejectedCount = mapInt(stats, Reservation.STATUS_REJECTED);
    int cancelledCount = mapInt(stats, Reservation.STATUS_CANCELLED);
    int totalReservations = pendingCount + approvedCount + completedCount + rejectedCount + cancelledCount;
    if (stats != null && stats.containsKey("TOTAL")) {
        totalReservations = mapInt(stats, "TOTAL");
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>System Admin dashboard — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>System Admin control panel</h1>
            <p>Institutional oversight of users, faculties, departments, resources, reservations, and maintenance schedules.</p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/resources/add" class="btn btn-primary">+ Add resource</a>
            <a href="<%= ctx %>/admin/users" class="btn btn-secondary">Manage users</a>
            <a href="<%= ctx %>/admin/settings" class="btn btn-secondary">System settings</a>
        </div>
    </div>
</div>

<div class="container">
    <% String error = (String) request.getAttribute("error");
       if (error != null && !error.trim().isEmpty()) { %>
        <div class="alert alert-error"><%= ValidationUtil.escapeHtml(error) %></div>
    <% } %>
    <div class="stats-grid">
        <div class="stat-card stat-card-accent-navy">
            <span class="stat-label">Registered users</span>
            <span class="stat-value"><%= totalUsers %></span>
            <span class="stat-sub"><%= blockedUsers %> blocked account(s)</span>
        </div>
        <div class="stat-card stat-card-accent-teal">
            <span class="stat-label">Total resources</span>
            <span class="stat-value"><%= totalResources %></span>
            <span class="stat-sub">Across all 4 resource types</span>
        </div>
        <div class="stat-card stat-card-accent-amber">
            <span class="stat-label">Pending reservations</span>
            <span class="stat-value"><%= pendingCount %></span>
            <span class="stat-sub"><%= totalReservations %> total reservations</span>
        </div>
        <div class="stat-card stat-card-accent-green">
            <span class="stat-label">Approved / completed</span>
            <span class="stat-value"><%= approvedCount %> / <%= completedCount %></span>
            <span class="stat-sub"><%= rejectedCount %> rejected &bull; <%= cancelledCount %> cancelled</span>
        </div>
        <div class="stat-card stat-card-accent-sky">
            <span class="stat-label">Academic structure</span>
            <span class="stat-value"><%= facultiesCount %> / <%= departmentsCount %></span>
            <span class="stat-sub">Faculties / departments</span>
        </div>
    </div>

    <div class="dash-grid">
        <a href="<%= ctx %>/admin/users" class="dash-card">
            <div class="dash-icon dash-icon-navy">U</div>
            <div>
                <div class="dash-label">User management</div>
                <div class="dash-desc">Edit accounts, assign roles, block or remove users</div>
            </div>
        </a>
        <a href="<%= ctx %>/resources" class="dash-card">
            <div class="dash-icon dash-icon-teal">R</div>
            <div>
                <div class="dash-label">All university resources</div>
                <div class="dash-desc">Search, add, update status, and inspect utilization</div>
            </div>
        </a>
        <a href="<%= ctx %>/reservations/manage" class="dash-card">
            <div class="dash-icon dash-icon-amber">A</div>
            <div>
                <div class="dash-label">Reservation approvals</div>
                <div class="dash-desc">Approve, reject, complete, or cancel reservations</div>
            </div>
        </a>
        <a href="<%= ctx %>/maintenance" class="dash-card">
            <div class="dash-icon dash-icon-sky">M</div>
            <div>
                <div class="dash-label">Maintenance schedules</div>
                <div class="dash-desc">Schedule resource windows for service and calibration</div>
            </div>
        </a>
        <a href="<%= ctx %>/admin/settings" class="dash-card">
            <div class="dash-icon dash-icon-green">S</div>
            <div>
                <div class="dash-label">System settings</div>
                <div class="dash-desc">Configure faculties, departments, categories, and policies</div>
            </div>
        </a>
    </div>

    <div class="card">
        <div class="card-header">
            <h2>Reservation status breakdown</h2>
            <a href="<%= ctx %>/reservations/manage" class="btn btn-sm btn-primary">Manage all reservations</a>
        </div>
        <div class="table-scroll">
            <table class="responsive-table">
                <thead>
                    <tr>
                        <th>Status</th>
                        <th>Count</th>
                        <th>Quick Filter</th>
                    </tr>
                </thead>
                <tbody>
                    <tr>
                        <td><span class="badge badge-pending">PENDING APPROVAL</span></td>
                        <td class="mono"><strong><%= pendingCount %></strong></td>
                        <td><a href="<%= ctx %>/reservations/manage?status=PENDING_APPROVAL">View pending</a></td>
                    </tr>
                    <tr>
                        <td><span class="badge badge-approved">APPROVED</span></td>
                        <td class="mono"><strong><%= approvedCount %></strong></td>
                        <td><a href="<%= ctx %>/reservations/manage?status=APPROVED">View approved</a></td>
                    </tr>
                    <tr>
                        <td><span class="badge badge-completed">COMPLETED</span></td>
                        <td class="mono"><strong><%= completedCount %></strong></td>
                        <td><a href="<%= ctx %>/reservations/manage?status=COMPLETED">View completed</a></td>
                    </tr>
                    <tr>
                        <td><span class="badge badge-rejected">REJECTED</span></td>
                        <td class="mono"><strong><%= rejectedCount %></strong></td>
                        <td><a href="<%= ctx %>/reservations/manage?status=REJECTED">View rejected</a></td>
                    </tr>
                    <tr>
                        <td><span class="badge badge-cancelled">CANCELLED</span></td>
                        <td class="mono"><strong><%= cancelledCount %></strong></td>
                        <td><a href="<%= ctx %>/reservations/manage?status=CANCELLED">View cancelled</a></td>
                    </tr>
                </tbody>
            </table>
        </div>
    </div>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
