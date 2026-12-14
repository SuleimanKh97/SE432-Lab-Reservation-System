<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="java.time.LocalDate" %>
<%@ page import="com.campus.labreservation.model.*" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%!
    private String maintBadge(String s) {
        if (MaintenanceSchedule.STATUS_SCHEDULED.equals(s)) return "badge-scheduled";
        if (MaintenanceSchedule.STATUS_IN_PROGRESS.equals(s)) return "badge-in-progress";
        if (MaintenanceSchedule.STATUS_COMPLETED.equals(s)) return "badge-completed";
        return "badge-cancelled";
    }
    private String formatLabel(String s) {
        return s == null ? "" : s.replace('_', ' ');
    }
%>
<%
    String ctx = request.getContextPath();
    request.setAttribute("activeNav", "maintenance");

    @SuppressWarnings("unchecked")
    List<Resource> resources = (List<Resource>) request.getAttribute("resources");
    if (resources == null) resources = Collections.emptyList();
    @SuppressWarnings("unchecked")
    List<MaintenanceSchedule> maintenanceList = (List<MaintenanceSchedule>) request.getAttribute("maintenanceList");
    if (maintenanceList == null) maintenanceList = Collections.emptyList();

    String success = (String) request.getAttribute("success");
    if (success == null) success = request.getParameter("success");
    String error = (String) request.getAttribute("error");
    if (error == null) error = request.getParameter("error");

    String todayStr = LocalDate.now().toString();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Maintenance schedules — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>Maintenance schedules</h1>
            <p>Schedule calibration, repairs, and downtime windows that automatically block overlapping reservations.</p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/resources" class="btn btn-secondary">Resource catalog</a>
            <a href="<%= ctx %>/reservations/manage" class="btn btn-primary">Manage reservations</a>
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

    <!-- Schedule Maintenance Form -->
    <div class="card">
        <div class="card-header">
            <h2>Schedule maintenance window</h2>
        </div>
        <div class="card-body">
            <form action="<%= ctx %>/maintenance" method="post" data-validate-time>
                <input type="hidden" name="action" value="create">
                <div class="form-grid-4">
                    <div class="form-group">
                        <label for="mResource">Resource <span class="required-star">*</span></label>
                        <select id="mResource" name="resourceId" required>
                            <option value="">-- Select resource --</option>
                            <% for (Resource res : resources) { %>
                                <option value="<%= res.getId() %>">
                                    <%= ValidationUtil.escapeHtml(res.getName()) %> (<%= ValidationUtil.escapeHtml(res.getLocation()) %>)
                                </option>
                            <% } %>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="mDate">Maintenance date <span class="required-star">*</span></label>
                        <input type="date" id="mDate" name="maintenanceDate" min="<%= todayStr %>" value="<%= todayStr %>" required>
                    </div>

                    <div class="form-group">
                        <label for="mStart">Start time <span class="required-star">*</span></label>
                        <input type="time" id="mStart" name="startTime" value="08:00" required>
                    </div>

                    <div class="form-group">
                        <label for="mEnd">End time <span class="required-star">*</span></label>
                        <input type="time" id="mEnd" name="endTime" value="12:00" required>
                    </div>
                </div>

                <div class="field-error hidden mt-sm" data-time-error></div>

                <div class="form-group mt-md">
                    <label for="mReason">Maintenance reason / work description <span class="required-star">*</span></label>
                    <input type="text" id="mReason" name="reason" required placeholder="e.g. Spectrometer laser calibration and safety inspection">
                </div>

                <div class="form-actions-end">
                    <button type="submit" class="btn btn-primary">Schedule maintenance</button>
                </div>
            </form>
        </div>
    </div>

    <!-- Scheduled Maintenance Table -->
    <div class="card">
        <div class="card-header">
            <h2>Scheduled maintenance windows (<%= maintenanceList.size() %>)</h2>
        </div>
        <div class="table-scroll">
            <% if (maintenanceList.isEmpty()) { %>
                <div class="empty-state">
                    <h3>No maintenance schedules recorded</h3>
                    <p>Use the form above to schedule maintenance downtime for any managed resource.</p>
                </div>
            <% } else { %>
            <table class="responsive-table">
                <thead>
                    <tr>
                        <th>Resource</th>
                        <th>Date &amp; Time Window</th>
                        <th>Reason</th>
                        <th>Scheduled By</th>
                        <th>Status</th>
                        <th>Update / Remove</th>
                    </tr>
                </thead>
                <tbody>
                <% for (MaintenanceSchedule m : maintenanceList) { %>
                    <tr>
                        <td>
                            <a href="<%= ctx %>/resources/detail?id=<%= m.getResourceId() %>">
                                <strong><%= ValidationUtil.escapeHtml(m.getResourceName() != null ? m.getResourceName() : "Resource #" + m.getResourceId()) %></strong>
                            </a>
                        </td>
                        <td class="mono">
                            <strong><%= m.getMaintenanceDate() %></strong><br>
                            <%= m.getStartTime() %>–<%= m.getEndTime() %>
                        </td>
                        <td><%= ValidationUtil.escapeHtml(m.getReason()) %></td>
                        <td><%= ValidationUtil.escapeHtml(m.getScheduledByName() != null ? m.getScheduledByName() : "Lab Admin") %></td>
                        <td><span class="badge <%= maintBadge(m.getStatus()) %>"><%= formatLabel(m.getStatus()) %></span></td>
                        <td>
                            <div class="action-group">
                                <form action="<%= ctx %>/maintenance" method="post" class="inline-form-compact">
                                    <input type="hidden" name="action" value="status">
                                    <input type="hidden" name="id" value="<%= m.getId() %>">
                                    <select name="status" aria-label="Maintenance status">
                                        <option value="SCHEDULED" <%= MaintenanceSchedule.STATUS_SCHEDULED.equals(m.getStatus()) ? "selected" : "" %>>Scheduled</option>
                                        <option value="IN_PROGRESS" <%= MaintenanceSchedule.STATUS_IN_PROGRESS.equals(m.getStatus()) ? "selected" : "" %>>In Progress</option>
                                        <option value="COMPLETED" <%= MaintenanceSchedule.STATUS_COMPLETED.equals(m.getStatus()) ? "selected" : "" %>>Completed</option>
                                        <option value="CANCELLED" <%= MaintenanceSchedule.STATUS_CANCELLED.equals(m.getStatus()) ? "selected" : "" %>>Cancelled</option>
                                    </select>
                                    <button type="submit" class="btn btn-sm btn-secondary">Save status</button>
                                </form>

                                <form action="<%= ctx %>/maintenance" method="post" class="inline-form-inline"
                                      onsubmit="return confirm('Delete this maintenance schedule?');">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="id" value="<%= m.getId() %>">
                                    <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                                </form>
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
