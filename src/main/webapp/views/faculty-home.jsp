<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="com.campus.labreservation.model.*" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%!
    private String resStatusBadge(String s) {
        if (Reservation.STATUS_APPROVED.equals(s)) return "badge-approved";
        if (Reservation.STATUS_PENDING_APPROVAL.equals(s)) return "badge-pending";
        if (Reservation.STATUS_REJECTED.equals(s)) return "badge-rejected";
        if (Reservation.STATUS_COMPLETED.equals(s)) return "badge-completed";
        return "badge-cancelled";
    }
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
    private String formatLabel(String s) {
        return s == null ? "" : s.replace('_', ' ');
    }
%>
<%
    String ctx = request.getContextPath();
    User user = (User) session.getAttribute("loggedUser");
    request.setAttribute("activeNav", "home");

    @SuppressWarnings("unchecked")
    List<Reservation> reservations = (List<Reservation>) request.getAttribute("reservations");
    if (reservations == null) reservations = Collections.emptyList();
    @SuppressWarnings("unchecked")
    List<Resource> resources = (List<Resource>) request.getAttribute("resources");
    if (resources == null) resources = Collections.emptyList();

    int totalRes = reservations.size();
    int pendingCount = 0, approvedCount = 0, completedCount = 0;
    for (Reservation r : reservations) {
        if (Reservation.STATUS_PENDING_APPROVAL.equals(r.getStatus())) pendingCount++;
        else if (Reservation.STATUS_APPROVED.equals(r.getStatus())) approvedCount++;
        else if (Reservation.STATUS_COMPLETED.equals(r.getStatus())) completedCount++;
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Faculty dashboard — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>Faculty portal — <%= user != null ? ValidationUtil.escapeHtml(user.getFullName()) : "Faculty" %></h1>
            <p>
                Research and teaching facility reservations
                <%= user != null && user.getFaculty() != null ? " &bull; " + ValidationUtil.escapeHtml(user.getFaculty()) : "" %>
                <%= user != null && user.getDepartment() != null ? " / " + ValidationUtil.escapeHtml(user.getDepartment()) : "" %>
            </p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/resources" class="btn btn-primary">Reserve resource</a>
            <a href="<%= ctx %>/reservations/my" class="btn btn-secondary">My reservations</a>
        </div>
    </div>
</div>

<div class="container">
    <% String error = (String) request.getAttribute("error");
       if (error != null && !error.trim().isEmpty()) { %>
        <div class="alert alert-error"><%= ValidationUtil.escapeHtml(error) %></div>
    <% } %>

    <div class="stats-grid">
        <div class="stat-card">
            <span class="stat-label">Total Reservations</span>
            <span class="stat-value"><%= totalRes %></span>
            <span class="stat-sub">Research and teaching requests</span>
        </div>
        <div class="stat-card">
            <span class="stat-label">Pending Approval</span>
            <span class="stat-value"><%= pendingCount %></span>
            <span class="stat-sub">Awaiting Lab Admin review</span>
        </div>
        <div class="stat-card">
            <span class="stat-label">Approved</span>
            <span class="stat-value"><%= approvedCount %></span>
            <span class="stat-sub">Confirmed active sessions</span>
        </div>
        <div class="stat-card">
            <span class="stat-label">Completed</span>
            <span class="stat-value"><%= completedCount %></span>
            <span class="stat-sub">Finished lab and room sessions</span>
        </div>
    </div>

    <div class="card">
        <div class="card-header">
            <h2>Recent research and teaching reservations</h2>
            <a href="<%= ctx %>/reservations/my" class="btn btn-sm btn-secondary">View all reservations</a>
        </div>
        <div class="table-scroll">
            <% if (reservations.isEmpty()) { %>
                <div class="empty-state">
                    <h3>No reservations recorded</h3>
                    <p>Reserve specialized scientific equipment, research laboratories, or meeting rooms for your courses and projects.</p>
                    <a href="<%= ctx %>/resources" class="btn btn-primary">Explore university resources</a>
                </div>
            <% } else { %>
            <table class="responsive-table">
                <thead>
                    <tr>
                        <th>Resource</th>
                        <th>Date &amp; Time</th>
                        <th>Purpose</th>
                        <th>Status</th>
                        <th>Action</th>
                    </tr>
                </thead>
                <tbody>
                <%
                    int limit = Math.min(reservations.size(), 6);
                    for (int i = 0; i < limit; i++) {
                        Reservation r = reservations.get(i);
                %>
                    <tr>
                        <td>
                            <strong><%= ValidationUtil.escapeHtml(r.getResourceName() != null ? r.getResourceName() : "Resource #" + r.getResourceId()) %></strong>
                            <% if (r.getResourceLocation() != null) { %>
                                <div class="cell-sub"><%= ValidationUtil.escapeHtml(r.getResourceLocation()) %></div>
                            <% } %>
                        </td>
                        <td class="mono">
                            <%= r.getReservationDate() %><br>
                            <%= r.getStartTime() %>–<%= r.getEndTime() %>
                        </td>
                        <td class="cell-purpose"><%= ValidationUtil.escapeHtml(r.getPurpose()) %></td>
                        <td><span class="badge <%= resStatusBadge(r.getStatus()) %>"><%= formatLabel(r.getStatus()) %></span></td>
                        <td>
                            <a href="<%= ctx %>/resources/detail?id=<%= r.getResourceId() %>" class="btn btn-sm btn-secondary">View resource</a>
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
            <h2>Specialized research and teaching resources</h2>
            <a href="<%= ctx %>/resources" class="btn btn-sm btn-primary">Search full catalog</a>
        </div>
        <div class="card-body">
            <% if (resources.isEmpty()) { %>
                <div class="empty-state">
                    <p class="mb-0">No resources are currently available in the catalog.</p>
                </div>
            <% } else { %>
            <div class="resource-grid">
                <%
                    int rLimit = Math.min(resources.size(), 6);
                    for (int i = 0; i < rLimit; i++) {
                        Resource res = resources.get(i);
                        boolean resAvailable = Resource.STATUS_AVAILABLE.equals(res.getAvailabilityStatus());
                %>
                <div class="resource-card">
                    <div class="resource-card-body">
                        <div class="badge-row-between">
                            <span class="badge <%= typeBadge(res.getResourceType()) %>"><%= formatLabel(res.getResourceType()) %></span>
                            <span class="badge <%= availBadge(res.getAvailabilityStatus()) %>"><% if (resAvailable) { %><span class="uiverse-pulse"></span><% } %><%= formatLabel(res.getAvailabilityStatus()) %></span>
                        </div>
                        <div class="resource-title"><%= ValidationUtil.escapeHtml(res.getName()) %></div>
                        <div class="resource-meta">
                            <span><%= ValidationUtil.escapeHtml(res.getDepartment() != null ? res.getDepartment() : res.getFaculty()) %></span>
                            <span><%= ValidationUtil.escapeHtml(res.getLocation()) %></span>
                        </div>
                        <% if (!res.isStudentAccessible()) { %>
                            <div><span class="badge badge-role-faculty">Faculty / Specialized Access</span></div>
                        <% } %>
                        <% if (res.getSpecificSummary() != null && !res.getSpecificSummary().isEmpty()) { %>
                            <div class="resource-summary"><%= ValidationUtil.escapeHtml(res.getSpecificSummary()) %></div>
                        <% } %>
                    </div>
                    <div class="resource-card-footer">
                        <span class="cell-sub mono"><%= ValidationUtil.escapeHtml(res.getOperatingHours() != null ? res.getOperatingHours() : "08:00-20:00") %></span>
                        <a href="<%= ctx %>/resources/detail?id=<%= res.getId() %>" class="btn btn-sm btn-primary">
                            <%= resAvailable ? "Reserve resource" : "View details" %>
                        </a>
                    </div>
                </div>
                <% } %>
            </div>
            <% } %>
        </div>
    </div>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
