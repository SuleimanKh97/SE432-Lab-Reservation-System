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
    private String resStatusBadge(String s) {
        if (Reservation.STATUS_APPROVED.equals(s)) return "badge-approved";
        if (Reservation.STATUS_PENDING_APPROVAL.equals(s)) return "badge-pending";
        if (Reservation.STATUS_REJECTED.equals(s)) return "badge-rejected";
        if (Reservation.STATUS_COMPLETED.equals(s)) return "badge-completed";
        return "badge-cancelled";
    }
    private String maintBadge(String s) {
        if (MaintenanceSchedule.STATUS_SCHEDULED.equals(s)) return "badge-scheduled";
        if (MaintenanceSchedule.STATUS_IN_PROGRESS.equals(s)) return "badge-in-progress";
        if (MaintenanceSchedule.STATUS_COMPLETED.equals(s)) return "badge-completed";
        return "badge-cancelled";
    }
    private String formatLabel(String s) {
        return s == null ? "" : s.replace('_', ' ');
    }
    private String statStr(Map<String, ?> map, String key, String fallbackKey) {
        if (map == null) return "0";
        Object v = map.get(key);
        if (v == null && fallbackKey != null) v = map.get(fallbackKey);
        if (v == null) return "0";
        if (v instanceof Double) return String.format("%.1f", (Double) v);
        return String.valueOf(v);
    }
%>
<%
    String ctx = request.getContextPath();
    request.setAttribute("activeNav", "resources");

    Resource res = (Resource) request.getAttribute("resource");
    if (res == null) {
        response.sendRedirect(ctx + "/resources");
        return;
    }

    boolean isAvailable = Resource.STATUS_AVAILABLE.equals(res.getAvailabilityStatus());

    @SuppressWarnings("unchecked")
    Map<String, Object> stats = (Map<String, Object>) request.getAttribute("stats");
    @SuppressWarnings("unchecked")
    List<Reservation> reservations = (List<Reservation>) request.getAttribute("reservations");
    if (reservations == null) reservations = Collections.emptyList();
    @SuppressWarnings("unchecked")
    List<MaintenanceSchedule> maintenanceSchedules = (List<MaintenanceSchedule>) request.getAttribute("maintenanceSchedules");
    if (maintenanceSchedules == null) maintenanceSchedules = Collections.emptyList();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Resource utilization and history — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <div class="badge-row mb-sm">
                <span class="badge <%= typeBadge(res.getResourceType()) %>"><%= formatLabel(res.getResourceType()) %></span>
                <span class="badge <%= availBadge(res.getAvailabilityStatus()) %>"><% if (isAvailable) { %><span class="uiverse-pulse"></span><% } %><%= formatLabel(res.getAvailabilityStatus()) %></span>
            </div>
            <h1>Utilization and history: <%= ValidationUtil.escapeHtml(res.getName()) %></h1>
            <p>
                <%= ValidationUtil.escapeHtml(res.getLocation()) %>
                <%= res.getDepartment() != null && !res.getDepartment().isEmpty() ? " &bull; " + ValidationUtil.escapeHtml(res.getDepartment()) : "" %>
            </p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/resources/detail?id=<%= res.getId() %>" class="btn btn-secondary">Resource details</a>
            <a href="<%= ctx %>/resources/edit?id=<%= res.getId() %>" class="btn btn-secondary">Edit resource</a>
            <a href="<%= ctx %>/resources" class="btn btn-primary">Back to catalog</a>
        </div>
    </div>
</div>

<div class="container">
    <div class="stats-grid">
        <div class="stat-card">
            <span class="stat-label">Total Requests</span>
            <span class="stat-value"><%= statStr(stats, "totalReservations", "total") %></span>
            <span class="stat-sub">All recorded reservations</span>
        </div>
        <div class="stat-card">
            <span class="stat-label">Approved</span>
            <span class="stat-value"><%= statStr(stats, "approvedCount", "approved") %></span>
            <span class="stat-sub">Active confirmed slots</span>
        </div>
        <div class="stat-card">
            <span class="stat-label">Completed</span>
            <span class="stat-value"><%= statStr(stats, "completedCount", "completed") %></span>
            <span class="stat-sub">Finished sessions</span>
        </div>
        <div class="stat-card">
            <span class="stat-label">Pending</span>
            <span class="stat-value"><%= statStr(stats, "pendingCount", "pending") %></span>
            <span class="stat-sub">Awaiting review</span>
        </div>
        <div class="stat-card">
            <span class="stat-label">Rejected / Cancelled</span>
            <span class="stat-value"><%= statStr(stats, "rejectedCount", "rejected") %> / <%= statStr(stats, "cancelledCount", "cancelled") %></span>
            <span class="stat-sub">Declined or withdrawn</span>
        </div>
        <div class="stat-card">
            <span class="stat-label">Approved Hours</span>
            <span class="stat-value"><%= statStr(stats, "totalApprovedHours", "approvedHours") %>h</span>
            <span class="stat-sub">Total reserved utilization</span>
        </div>
    </div>

    <div class="card">
        <div class="card-header">
            <h2>Reservation history (<%= reservations.size() %>)</h2>
        </div>
        <div class="table-scroll">
            <% if (reservations.isEmpty()) { %>
                <div class="empty-state">
                    <p class="mb-0">No reservation history is recorded for this resource.</p>
                </div>
            <% } else { %>
            <table class="responsive-table">
                <thead>
                    <tr>
                        <th>ID</th>
                        <th>Requester</th>
                        <th>Date &amp; Slot</th>
                        <th>Purpose</th>
                        <th>Status</th>
                        <th>Notes / Rejection</th>
                    </tr>
                </thead>
                <tbody>
                <% for (Reservation r : reservations) { %>
                    <tr>
                        <td class="mono">#<%= r.getId() %></td>
                        <td>
                            <strong><%= ValidationUtil.escapeHtml(r.getUserName() != null ? r.getUserName() : "User #" + r.getUserId()) %></strong>
                            <% if (r.getUserEmail() != null) { %>
                                <div class="cell-sub"><%= ValidationUtil.escapeHtml(r.getUserEmail()) %></div>
                            <% } %>
                        </td>
                        <td class="mono"><%= r.getReservationDate() %><br><%= r.getStartTime() %>–<%= r.getEndTime() %></td>
                        <td class="cell-purpose"><%= ValidationUtil.escapeHtml(r.getPurpose()) %></td>
                        <td><span class="badge <%= resStatusBadge(r.getStatus()) %>"><%= formatLabel(r.getStatus()) %></span></td>
                        <td class="cell-purpose"><%= r.getRejectionReason() != null ? ValidationUtil.escapeHtml(r.getRejectionReason()) : "—" %></td>
                    </tr>
                <% } %>
                </tbody>
            </table>
            <% } %>
        </div>
    </div>

    <div class="card">
        <div class="card-header">
            <h2>Maintenance history (<%= maintenanceSchedules.size() %>)</h2>
            <a href="<%= ctx %>/maintenance" class="btn btn-sm btn-secondary">Manage maintenance</a>
        </div>
        <div class="table-scroll">
            <% if (maintenanceSchedules.isEmpty()) { %>
                <div class="empty-state">
                    <p class="mb-0">No maintenance history is recorded for this resource.</p>
                </div>
            <% } else { %>
            <table class="responsive-table">
                <thead>
                    <tr>
                        <th>Date</th>
                        <th>Window</th>
                        <th>Reason</th>
                        <th>Scheduled By</th>
                        <th>Status</th>
                    </tr>
                </thead>
                <tbody>
                <% for (MaintenanceSchedule m : maintenanceSchedules) { %>
                    <tr>
                        <td class="mono"><%= m.getMaintenanceDate() %></td>
                        <td class="mono"><%= m.getStartTime() %>–<%= m.getEndTime() %></td>
                        <td class="cell-purpose"><%= ValidationUtil.escapeHtml(m.getReason()) %></td>
                        <td><%= ValidationUtil.escapeHtml(m.getScheduledByName() != null ? m.getScheduledByName() : "Lab Admin") %></td>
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
