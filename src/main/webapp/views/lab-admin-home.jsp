<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="com.campus.labreservation.model.*" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%!
    private String availBadge(String s) {
        if (Resource.STATUS_AVAILABLE.equals(s)) return "badge-available";
        if (Resource.STATUS_UNDER_MAINTENANCE.equals(s)) return "badge-maintenance";
        if (Resource.STATUS_UNAVAILABLE.equals(s)) return "badge-unavailable";
        return "badge-inactive";
    }
    private String typeBadge(String t) {
        if (Resource.TYPE_LABORATORY.equals(t)) return "badge-type-lab";
        if (Resource.TYPE_COMPUTER_WORKSTATION.equals(t)) return "badge-type-workstation";
        if (Resource.TYPE_SCIENTIFIC_EQUIPMENT.equals(t)) return "badge-type-equipment";
        return "badge-type-meeting";
    }
    private String maintBadge(String s) {
        if (MaintenanceSchedule.STATUS_SCHEDULED.equals(s)) return "badge-scheduled";
        if (MaintenanceSchedule.STATUS_IN_PROGRESS.equals(s)) return "badge-in-progress";
        if (MaintenanceSchedule.STATUS_COMPLETED.equals(s)) return "badge-completed";
        return "badge-cancelled";
    }
    private int statVal(Map<String, ?> map, String key) {
        if (map == null || !map.containsKey(key) || map.get(key) == null) return 0;
        Object v = map.get(key);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }
    private String formatLabel(String s) {
        return s == null ? "" : s.replace('_', ' ');
    }
%>
<%
    String ctx = request.getContextPath();
    User user = (User) session.getAttribute("loggedUser");
    request.setAttribute("activeNav", "home");

    @SuppressWarnings("unchecked")
    List<Resource> resources = (List<Resource>) request.getAttribute("resources");
    if (resources == null) resources = Collections.emptyList();
    @SuppressWarnings("unchecked")
    List<Reservation> pendingReservations = (List<Reservation>) request.getAttribute("pendingReservations");
    if (pendingReservations == null) pendingReservations = Collections.emptyList();
    @SuppressWarnings("unchecked")
    List<MaintenanceSchedule> maintenanceList = (List<MaintenanceSchedule>) request.getAttribute("maintenanceList");
    if (maintenanceList == null) maintenanceList = Collections.emptyList();
    @SuppressWarnings("unchecked")
    Map<String, Object> stats = (Map<String, Object>) request.getAttribute("stats");

    int approvedCount = statVal(stats, Reservation.STATUS_APPROVED);
    if (approvedCount == 0) approvedCount = statVal(stats, "approvedCount");
    int completedCount = statVal(stats, Reservation.STATUS_COMPLETED);
    if (completedCount == 0) completedCount = statVal(stats, "completedCount");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Lab Admin dashboard — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>Lab Admin dashboard</h1>
            <p>
                Managing resources and reservations for
                <%= user != null && user.getDepartment() != null ? ValidationUtil.escapeHtml(user.getDepartment()) : "Assigned Facilities" %>.
            </p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/resources/add" class="btn btn-primary">+ Add resource</a>
            <a href="<%= ctx %>/reservations/manage" class="btn btn-secondary">Review approvals (<%= pendingReservations.size() %>)</a>
            <a href="<%= ctx %>/maintenance" class="btn btn-secondary">Schedule maintenance</a>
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
            <span class="stat-label">Managed resources</span>
            <span class="stat-value"><%= resources.size() %></span>
            <span class="stat-sub">Laboratories, workstations &amp; equipment</span>
        </div>
        <div class="stat-card stat-card-accent-amber">
            <span class="stat-label">Pending approvals</span>
            <span class="stat-value"><%= pendingReservations.size() %></span>
            <span class="stat-sub">Requests awaiting review</span>
        </div>
        <div class="stat-card stat-card-accent-green">
            <span class="stat-label">Approved reservations</span>
            <span class="stat-value"><%= approvedCount %></span>
            <span class="stat-sub"><%= completedCount %> completed reservation(s)</span>
        </div>
        <div class="stat-card stat-card-accent-teal">
            <span class="stat-label">Maintenance schedules</span>
            <span class="stat-value"><%= maintenanceList.size() %></span>
            <span class="stat-sub">Scheduled &amp; tracked windows</span>
        </div>
    </div>

    <div class="card">
        <div class="card-header">
            <h2>Pending reservation requests</h2>
            <a href="<%= ctx %>/reservations/manage?status=PENDING_APPROVAL" class="btn btn-sm btn-primary">Open approval queue</a>
        </div>
        <div class="table-scroll">
            <% if (pendingReservations.isEmpty()) { %>
                <div class="empty-state">
                    <h3>No pending reservation requests</h3>
                    <p>All requests for your managed resources have been reviewed.</p>
                </div>
            <% } else { %>
            <table class="responsive-table">
                <thead>
                    <tr>
                        <th>Requester</th>
                        <th>Resource</th>
                        <th>Date &amp; Slot</th>
                        <th>Purpose</th>
                        <th>Action</th>
                    </tr>
                </thead>
                <tbody>
                <%
                    int pLim = Math.min(pendingReservations.size(), 8);
                    for (int i = 0; i < pLim; i++) {
                        Reservation r = pendingReservations.get(i);
                %>
                    <tr>
                        <td>
                            <strong><%= ValidationUtil.escapeHtml(r.getUserName() != null ? r.getUserName() : "User #" + r.getUserId()) %></strong>
                            <% if (r.getUserRole() != null) { %>
                                <div class="cell-sub"><%= formatLabel(r.getUserRole()) %></div>
                            <% } %>
                        </td>
                        <td><%= ValidationUtil.escapeHtml(r.getResourceName() != null ? r.getResourceName() : "Resource #" + r.getResourceId()) %></td>
                        <td class="mono"><%= r.getReservationDate() %><br><%= r.getStartTime() %>–<%= r.getEndTime() %></td>
                        <td class="cell-purpose"><%= ValidationUtil.escapeHtml(r.getPurpose()) %></td>
                        <td>
                            <a href="<%= ctx %>/reservations/manage?status=PENDING_APPROVAL" class="btn btn-sm btn-primary">Review request</a>
                        </td>
                    </tr>
                <% } %>
                </tbody>
            </table>
            <% } %>
        </div>
    </div>

    <div class="card">
        <div class="card-header">
            <h2>Managed resources</h2>
            <a href="<%= ctx %>/resources/add" class="btn btn-sm btn-primary">+ Add resource</a>
        </div>
        <div class="table-scroll">
            <% if (resources.isEmpty()) { %>
                <div class="empty-state">
                    <h3>No managed resources assigned</h3>
                    <p>Add a laboratory, computer workstation, scientific equipment unit, or meeting room to begin.</p>
                    <a href="<%= ctx %>/resources/add" class="btn btn-primary">Add resource</a>
                </div>
            <% } else { %>
            <table class="responsive-table">
                <thead>
                    <tr>
                        <th>Name</th>
                        <th>Type</th>
                        <th>Location</th>
                        <th>Status</th>
                        <th>Actions</th>
                    </tr>
                </thead>
                <tbody>
                <% for (Resource res : resources) { %>
                    <tr>
                        <td>
                            <strong><%= ValidationUtil.escapeHtml(res.getName()) %></strong>
                            <div class="cell-sub"><%= ValidationUtil.escapeHtml(res.getDepartment() != null ? res.getDepartment() : "") %></div>
                        </td>
                        <td><span class="badge <%= typeBadge(res.getResourceType()) %>"><%= formatLabel(res.getResourceType()) %></span></td>
                        <td><%= ValidationUtil.escapeHtml(res.getLocation()) %></td>
                        <td>
                            <span class="badge <%= availBadge(res.getAvailabilityStatus()) %>">
                                <% if (Resource.STATUS_AVAILABLE.equals(res.getAvailabilityStatus())) { %><span class="uiverse-pulse"></span><% } %>
                                <%= formatLabel(res.getAvailabilityStatus()) %>
                            </span>
                        </td>
                        <td>
                            <div class="action-group">
                                <a href="<%= ctx %>/resources/edit?id=<%= res.getId() %>" class="btn btn-sm btn-secondary">Edit</a>
                                <a href="<%= ctx %>/resources/history?id=<%= res.getId() %>" class="btn btn-sm btn-primary">History</a>
                            </div>
                        </td>
                    </tr>
                <% } %>
                </tbody>
            </table>
            <% } %>
        </div>
    </div>

    <div class="card">
        <div class="card-header">
            <h2>Upcoming maintenance schedules</h2>
            <a href="<%= ctx %>/maintenance" class="btn btn-sm btn-secondary">Manage maintenance</a>
        </div>
        <div class="table-scroll">
            <% if (maintenanceList.isEmpty()) { %>
                <div class="empty-state">
                    <h3>No maintenance schedules recorded</h3>
                    <p>Schedule maintenance windows when a resource requires calibration or repair.</p>
                    <a href="<%= ctx %>/maintenance" class="btn btn-secondary">Schedule maintenance</a>
                </div>
            <% } else { %>
            <table class="responsive-table">
                <thead>
                    <tr>
                        <th>Resource</th>
                        <th>Date &amp; Time</th>
                        <th>Reason</th>
                        <th>Status</th>
                    </tr>
                </thead>
                <tbody>
                <%
                    int mLim = Math.min(maintenanceList.size(), 6);
                    for (int i = 0; i < mLim; i++) {
                        MaintenanceSchedule m = maintenanceList.get(i);
                %>
                    <tr>
                        <td><strong><%= ValidationUtil.escapeHtml(m.getResourceName() != null ? m.getResourceName() : "Resource #" + m.getResourceId()) %></strong></td>
                        <td class="mono"><%= m.getMaintenanceDate() %> &middot; <%= m.getStartTime() %>–<%= m.getEndTime() %></td>
                        <td><%= ValidationUtil.escapeHtml(m.getReason()) %></td>
                        <td><span class="badge <%= maintBadge(m.getStatus()) %>"><%= formatLabel(m.getStatus()) %></span></td>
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
