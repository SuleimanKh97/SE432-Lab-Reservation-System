<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="java.time.LocalDateTime" %>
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
    private String formatLabel(String s) {
        return s == null ? "" : s.replace('_', ' ');
    }
%>
<%
    String ctx = request.getContextPath();
    request.setAttribute("activeNav", "my-reservations");

    @SuppressWarnings("unchecked")
    List<Reservation> reservations = (List<Reservation>) request.getAttribute("reservations");
    if (reservations == null) reservations = Collections.emptyList();

    @SuppressWarnings("unchecked")
    Map<Integer, List<ReservationApprovalHistory>> historyMap =
            (Map<Integer, List<ReservationApprovalHistory>>) request.getAttribute("historyMap");

    String success = (String) request.getAttribute("success");
    if (success == null) success = request.getParameter("success");
    String error = (String) request.getAttribute("error");
    if (error == null) error = request.getParameter("error");

    LocalDateTime now = LocalDateTime.now();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My reservations — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>My reservations</h1>
            <p>Track approval status, review audit logs, and manage upcoming university resource reservations.</p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/resources" class="btn btn-primary">+ New reservation</a>
        </div>
    </div>
</div>

<div class="container">
    <% if (success != null && !success.trim().isEmpty()) { %>
        <div class="alert alert-success">
            <%= "submitted".equals(success) ? "Reservation submitted. Current status is Pending Approval."
                : ("cancelled".equals(success) ? "Reservation cancelled. The time slot has been released."
                : ValidationUtil.escapeHtml(success)) %>
        </div>
    <% } %>
    <% if (error != null && !error.trim().isEmpty()) { %>
        <div class="alert alert-error"><%= ValidationUtil.escapeHtml(error) %></div>
    <% } %>

    <div class="card">
        <div class="card-header">
            <h2>Reservation history (<%= reservations.size() %>)</h2>
        </div>
        <div class="table-scroll">
            <% if (reservations.isEmpty()) { %>
                <div class="empty-state">
                    <h3>No reservations recorded</h3>
                    <p>Search available laboratories, computer workstations, scientific equipment, and meeting rooms to request a time slot.</p>
                    <a href="<%= ctx %>/resources" class="btn btn-primary">Browse resources</a>
                </div>
            <% } else { %>
            <table class="responsive-table">
                <thead>
                    <tr>
                        <th>Resource</th>
                        <th>Date &amp; Time</th>
                        <th>Purpose</th>
                        <th>Status &amp; Details</th>
                        <th>History</th>
                        <th>Actions</th>
                    </tr>
                </thead>
                <tbody>
                <% for (Reservation r : reservations) {
                    boolean cancellableStatus = Reservation.STATUS_PENDING_APPROVAL.equals(r.getStatus())
                            || Reservation.STATUS_APPROVED.equals(r.getStatus());
                    boolean inFuture = r.getReservationDate() != null && r.getStartTime() != null
                            && LocalDateTime.of(r.getReservationDate(), r.getStartTime()).isAfter(now);
                    boolean canCancel = cancellableStatus && inFuture;

                    List<ReservationApprovalHistory> hist = (historyMap != null) ? historyMap.get(r.getId()) : null;
                %>
                    <tr>
                        <td>
                            <a href="<%= ctx %>/resources/detail?id=<%= r.getResourceId() %>">
                                <strong><%= ValidationUtil.escapeHtml(r.getResourceName() != null ? r.getResourceName() : "Resource #" + r.getResourceId()) %></strong>
                            </a>
                            <div class="cell-sub">
                                <%= formatLabel(r.getResourceType()) %>
                                <% if (r.getResourceLocation() != null && !r.getResourceLocation().isEmpty()) { %>
                                    &bull; <%= ValidationUtil.escapeHtml(r.getResourceLocation()) %>
                                <% } %>
                            </div>
                        </td>
                        <td class="mono">
                            <strong><%= r.getReservationDate() %></strong><br>
                            <%= r.getStartTime() %>–<%= r.getEndTime() %>
                        </td>
                        <td class="cell-purpose"><%= ValidationUtil.escapeHtml(r.getPurpose()) %></td>
                        <td>
                            <span class="badge <%= resStatusBadge(r.getStatus()) %>"><%= formatLabel(r.getStatus()) %></span>
                            <% if (Reservation.STATUS_REJECTED.equals(r.getStatus()) && r.getRejectionReason() != null && !r.getRejectionReason().isEmpty()) { %>
                                <div class="field-error mt-xs">
                                    Reason: <%= ValidationUtil.escapeHtml(r.getRejectionReason()) %>
                                </div>
                            <% } %>
                        </td>
                        <td>
                            <% if (hist != null && !hist.isEmpty()) { %>
                                <button type="button" class="history-toggle" data-history-toggle="hist-<%= r.getId() %>">
                                    View log (<%= hist.size() %>)
                                </button>
                                <ul id="hist-<%= r.getId() %>" class="history-list hidden">
                                    <% for (ReservationApprovalHistory h : hist) { %>
                                        <li>
                                            <strong><%= formatLabel(h.getNewStatus()) %></strong>
                                            <% if (h.getActionByName() != null) { %> by <%= ValidationUtil.escapeHtml(h.getActionByName()) %><% } %>
                                            <% if (h.getNotes() != null && !h.getNotes().isEmpty()) { %>
                                                <div class="cell-sub"><%= ValidationUtil.escapeHtml(h.getNotes()) %></div>
                                            <% } %>
                                            <% if (h.getActionAt() != null) { %>
                                                <div class="cell-sub mono"><%= h.getActionAt() %></div>
                                            <% } %>
                                        </li>
                                    <% } %>
                                </ul>
                            <% } else { %>
                                <span class="cell-sub">—</span>
                            <% } %>
                        </td>
                        <td>
                            <% if (canCancel) { %>
                                <form action="<%= ctx %>/reservations/cancel" method="post" class="inline-form-inline"
                                      onsubmit="return confirm('Cancel this reservation? The time slot will become available to other users.');">
                                    <input type="hidden" name="reservationId" value="<%= r.getId() %>">
                                    <button type="submit" class="btn btn-sm btn-danger">Cancel reservation</button>
                                </form>
                            <% } else { %>
                                <span class="cell-sub">—</span>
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
