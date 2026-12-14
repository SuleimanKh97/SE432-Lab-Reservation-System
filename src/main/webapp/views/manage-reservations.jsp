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
    private String roleBadge(String r) {
        if (User.ROLE_SYSTEM_ADMIN.equals(r)) return "badge-role-system-admin";
        if (User.ROLE_LAB_ADMIN.equals(r)) return "badge-role-lab-admin";
        if (User.ROLE_FACULTY.equals(r)) return "badge-role-faculty";
        return "badge-role-student";
    }
    private String formatLabel(String s) {
        return s == null ? "" : s.replace('_', ' ');
    }
%>
<%
    String ctx = request.getContextPath();
    request.setAttribute("activeNav", "manage-reservations");

    @SuppressWarnings("unchecked")
    List<Reservation> reservations = (List<Reservation>) request.getAttribute("reservations");
    if (reservations == null) reservations = Collections.emptyList();
    @SuppressWarnings("unchecked")
    List<Resource> resources = (List<Resource>) request.getAttribute("resources");
    if (resources == null) resources = Collections.emptyList();
    @SuppressWarnings("unchecked")
    Map<Integer, List<ReservationApprovalHistory>> historyMap =
            (Map<Integer, List<ReservationApprovalHistory>>) request.getAttribute("historyMap");

    String statusFilter = request.getParameter("status") != null ? request.getParameter("status") : "";
    String resourceIdFilter = request.getParameter("resourceId") != null ? request.getParameter("resourceId") : "";

    String success = (String) request.getAttribute("success");
    if (success == null) success = request.getParameter("success");
    String error = (String) request.getAttribute("error");
    if (error == null) error = request.getParameter("error");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Manage reservations — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>Manage reservations and approvals</h1>
            <p>Review pending requests, approve or reject reservations with an audit trail, and record completed sessions.</p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/maintenance" class="btn btn-secondary">Maintenance schedules</a>
            <a href="<%= ctx %>/resources" class="btn btn-primary">Resource catalog</a>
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

    <!-- Filter Bar -->
    <div class="filter-panel">
        <form action="<%= ctx %>/reservations/manage" method="get">
            <div class="form-grid-2">
                <div class="form-group">
                    <label for="fStatus">Filter by status</label>
                    <select id="fStatus" name="status">
                        <option value="">All statuses</option>
                        <option value="PENDING_APPROVAL" <%= "PENDING_APPROVAL".equals(statusFilter) ? "selected" : "" %>>Pending Approval</option>
                        <option value="APPROVED" <%= "APPROVED".equals(statusFilter) ? "selected" : "" %>>Approved</option>
                        <option value="COMPLETED" <%= "COMPLETED".equals(statusFilter) ? "selected" : "" %>>Completed</option>
                        <option value="REJECTED" <%= "REJECTED".equals(statusFilter) ? "selected" : "" %>>Rejected</option>
                        <option value="CANCELLED" <%= "CANCELLED".equals(statusFilter) ? "selected" : "" %>>Cancelled</option>
                    </select>
                </div>

                <div class="form-group">
                    <label for="fResource">Filter by resource</label>
                    <select id="fResource" name="resourceId">
                        <option value="">All managed resources</option>
                        <% for (Resource res : resources) { %>
                            <option value="<%= res.getId() %>" <%= String.valueOf(res.getId()).equals(resourceIdFilter) ? "selected" : "" %>>
                                <%= ValidationUtil.escapeHtml(res.getName()) %>
                            </option>
                        <% } %>
                    </select>
                </div>
            </div>

            <div class="filter-actions">
                <button type="submit" class="btn btn-primary">Apply filters</button>
                <a href="<%= ctx %>/reservations/manage" class="btn btn-secondary">Clear filters</a>
            </div>
        </form>
    </div>

    <div class="card">
        <div class="card-header">
            <h2>Reservation requests (<%= reservations.size() %>)</h2>
        </div>
        <div class="table-scroll">
            <% if (reservations.isEmpty()) { %>
                <div class="empty-state">
                    <h3>No reservations match the current filters</h3>
                    <p>Clear the active filters or wait for new requests to be submitted.</p>
                    <a href="<%= ctx %>/reservations/manage" class="btn btn-secondary">Clear filters</a>
                </div>
            <% } else { %>
            <table class="responsive-table">
                <thead>
                    <tr>
                        <th>ID</th>
                        <th>Requester</th>
                        <th>Resource</th>
                        <th>Date &amp; Slot</th>
                        <th>Purpose</th>
                        <th>Status &amp; History</th>
                        <th>Actions</th>
                    </tr>
                </thead>
                <tbody>
                <% for (Reservation r : reservations) {
                    List<ReservationApprovalHistory> hist = (historyMap != null) ? historyMap.get(r.getId()) : null;
                %>
                    <tr>
                        <td class="mono">#<%= r.getId() %></td>
                        <td>
                            <strong><%= ValidationUtil.escapeHtml(r.getUserName() != null ? r.getUserName() : "User #" + r.getUserId()) %></strong>
                            <% if (r.getUserEmail() != null) { %>
                                <div class="cell-sub"><%= ValidationUtil.escapeHtml(r.getUserEmail()) %></div>
                            <% } %>
                            <% if (r.getUserRole() != null) { %>
                                <div class="mt-xs"><span class="badge <%= roleBadge(r.getUserRole()) %>"><%= formatLabel(r.getUserRole()) %></span></div>
                            <% } %>
                        </td>
                        <td>
                            <a href="<%= ctx %>/resources/detail?id=<%= r.getResourceId() %>">
                                <strong><%= ValidationUtil.escapeHtml(r.getResourceName() != null ? r.getResourceName() : "Resource #" + r.getResourceId()) %></strong>
                            </a>
                            <% if (r.getResourceLocation() != null) { %>
                                <div class="cell-sub"><%= ValidationUtil.escapeHtml(r.getResourceLocation()) %></div>
                            <% } %>
                        </td>
                        <td class="mono">
                            <strong><%= r.getReservationDate() %></strong><br>
                            <%= r.getStartTime() %>–<%= r.getEndTime() %>
                        </td>
                        <td class="cell-purpose"><%= ValidationUtil.escapeHtml(r.getPurpose()) %></td>
                        <td>
                            <span class="badge <%= resStatusBadge(r.getStatus()) %>"><%= formatLabel(r.getStatus()) %></span>
                            <% if (Reservation.STATUS_REJECTED.equals(r.getStatus()) && r.getRejectionReason() != null) { %>
                                <div class="cell-sub text-danger mt-xs">
                                    Reason: <%= ValidationUtil.escapeHtml(r.getRejectionReason()) %>
                                </div>
                            <% } %>
                            <% if (hist != null && !hist.isEmpty()) { %>
                                <div class="mt-xs">
                                    <button type="button" class="history-toggle" data-history-toggle="mhist-<%= r.getId() %>">
                                        Audit log (<%= hist.size() %>)
                                    </button>
                                    <ul id="mhist-<%= r.getId() %>" class="history-list hidden">
                                        <% for (ReservationApprovalHistory h : hist) { %>
                                            <li>
                                                <strong><%= formatLabel(h.getNewStatus()) %></strong>
                                                <% if (h.getActionByName() != null) { %> by <%= ValidationUtil.escapeHtml(h.getActionByName()) %><% } %>
                                                <% if (h.getNotes() != null && !h.getNotes().isEmpty()) { %>
                                                    — <%= ValidationUtil.escapeHtml(h.getNotes()) %>
                                                <% } %>
                                            </li>
                                        <% } %>
                                    </ul>
                                </div>
                            <% } %>
                        </td>
                        <td>
                            <% if (Reservation.STATUS_PENDING_APPROVAL.equals(r.getStatus())) { %>
                                <div class="action-group">
                                    <form action="<%= ctx %>/reservations/action" method="post" class="inline-form-inline">
                                        <input type="hidden" name="reservationId" value="<%= r.getId() %>">
                                        <input type="hidden" name="action" value="APPROVE">
                                        <button type="submit" class="btn btn-sm btn-success">Approve request</button>
                                    </form>
                                    <button type="button" class="btn btn-sm btn-danger" data-reject-toggle="reject-<%= r.getId() %>">Reject</button>
                                </div>
                                <div id="reject-<%= r.getId() %>" class="reject-box hidden">
                                    <form action="<%= ctx %>/reservations/action" method="post">
                                        <input type="hidden" name="reservationId" value="<%= r.getId() %>">
                                        <input type="hidden" name="action" value="REJECT">
                                        <label for="reason-<%= r.getId() %>">Rejection reason *</label>
                                        <input type="text" id="reason-<%= r.getId() %>" name="reason" required
                                               placeholder="State reason for rejection">
                                        <button type="submit" class="btn btn-sm btn-danger w-full">Confirm rejection</button>
                                    </form>
                                </div>
                            <% } else if (Reservation.STATUS_APPROVED.equals(r.getStatus())) { %>
                                <div class="action-group">
                                    <form action="<%= ctx %>/reservations/action" method="post" class="inline-form-inline">
                                        <input type="hidden" name="reservationId" value="<%= r.getId() %>">
                                        <input type="hidden" name="action" value="COMPLETE">
                                        <button type="submit" class="btn btn-sm btn-primary">Mark completed</button>
                                    </form>
                                    <form action="<%= ctx %>/reservations/action" method="post" class="inline-form-inline"
                                          onsubmit="return confirm('Cancel this approved reservation?');">
                                        <input type="hidden" name="reservationId" value="<%= r.getId() %>">
                                        <input type="hidden" name="action" value="CANCEL">
                                        <button type="submit" class="btn btn-sm btn-danger">Cancel reservation</button>
                                    </form>
                                </div>
                            <% } else { %>
                                <span class="cell-sub">No actions</span>
                            <% } %>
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
