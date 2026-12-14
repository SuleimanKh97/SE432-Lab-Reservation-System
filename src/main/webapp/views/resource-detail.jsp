<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="java.time.LocalDate" %>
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
    private String formatLabel(String s) {
        return s == null ? "" : s.replace('_', ' ');
    }
    private String safe(String s) {
        return (s == null || s.trim().isEmpty()) ? "—" : ValidationUtil.escapeHtml(s);
    }
%>
<%
    String ctx = request.getContextPath();
    User user = (User) session.getAttribute("loggedUser");
    String userRole = (String) session.getAttribute("userRole");
    if (userRole == null && user != null) userRole = user.getRole();
    boolean isFaculty = User.ROLE_FACULTY.equals(userRole);
    boolean isSysAdmin = User.ROLE_SYSTEM_ADMIN.equals(userRole);
    boolean isLabAdmin = User.ROLE_LAB_ADMIN.equals(userRole);
    request.setAttribute("activeNav", "resources");

    Resource res = (Resource) request.getAttribute("resource");
    if (res == null) {
        response.sendRedirect(ctx + "/resources");
        return;
    }

    @SuppressWarnings("unchecked")
    List<Reservation> resourceReservations = (List<Reservation>) request.getAttribute("resourceReservations");
    if (resourceReservations == null) resourceReservations = Collections.emptyList();
    @SuppressWarnings("unchecked")
    List<MaintenanceSchedule> maintenanceSchedules = (List<MaintenanceSchedule>) request.getAttribute("maintenanceSchedules");
    if (maintenanceSchedules == null) maintenanceSchedules = Collections.emptyList();

    List<Reservation> activeReservations = new ArrayList<>();
    for (Reservation r : resourceReservations) {
        if (!Reservation.STATUS_CANCELLED.equals(r.getStatus()) && !Reservation.STATUS_REJECTED.equals(r.getStatus())) {
            activeReservations.add(r);
        }
    }

    String error = (String) request.getAttribute("error");
    if (error == null) error = request.getParameter("error");
    String success = (String) request.getAttribute("success");
    if (success == null) success = request.getParameter("success");

    boolean canManage = isSysAdmin || (isLabAdmin && user != null && (
            (res.getManagedByLabAdminId() != null && res.getManagedByLabAdminId().intValue() == user.getId()) ||
            (user.getDepartment() != null && res.getDepartment() != null && user.getDepartment().equalsIgnoreCase(res.getDepartment()))
    ));
    boolean isAvailable = Resource.STATUS_AVAILABLE.equals(res.getAvailabilityStatus());
    String todayStr = LocalDate.now().toString();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= ValidationUtil.escapeHtml(res.getName()) %> — UniLab Reserve</title>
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
                <% if (!res.isStudentAccessible()) { %>
                    <span class="badge badge-role-faculty">Faculty / Authorized Staff</span>
                <% } %>
            </div>
            <h1><%= ValidationUtil.escapeHtml(res.getName()) %></h1>
            <p><%= safe(res.getFaculty()) %> &bull; <%= safe(res.getDepartment()) %> &bull; <%= safe(res.getLocation()) %></p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/resources" class="btn btn-secondary">Back to catalog</a>
            <% if (canManage) { %>
                <a href="<%= ctx %>/resources/edit?id=<%= res.getId() %>" class="btn btn-secondary">Edit resource</a>
                <a href="<%= ctx %>/resources/history?id=<%= res.getId() %>" class="btn btn-primary">Utilization and history</a>
            <% } %>
        </div>
    </div>
</div>

<div class="container">
    <% if (error != null && !error.trim().isEmpty()) { %>
        <div class="alert alert-error"><%= ValidationUtil.escapeHtml(error) %></div>
    <% } %>
    <% if (success != null && !success.trim().isEmpty()) { %>
        <div class="alert alert-success"><%= ValidationUtil.escapeHtml(success) %></div>
    <% } %>

    <div class="detail-layout">
        <!-- Main Column -->
        <div>
            <div class="card">
                <div class="card-body">
                    <% if (res.getImagePath() != null && !res.getImagePath().trim().isEmpty()) { %>
                        <img src="<%= ctx %>/uploads/<%= ValidationUtil.escapeHtml(res.getImagePath()) %>"
                             alt="<%= ValidationUtil.escapeHtml(res.getName()) %>" class="detail-hero-img">
                    <% } %>

                    <span class="section-label">Overview</span>
                    <h2>Resource specifications</h2>
                    <p class="mb-md">
                        <%= safe(res.getDescription()) %>
                    </p>

                    <div class="spec-grid">
                        <div class="spec-item">
                            <div class="spec-key">Category</div>
                            <div class="spec-val"><%= safe(res.getCategory()) %></div>
                        </div>
                        <div class="spec-item">
                            <div class="spec-key">Location</div>
                            <div class="spec-val"><%= safe(res.getLocation()) %></div>
                        </div>
                        <div class="spec-item">
                            <div class="spec-key">Capacity</div>
                            <div class="spec-val"><%= res.getCapacity() != null ? res.getCapacity() + " person(s) / units" : "—" %></div>
                        </div>
                        <div class="spec-item">
                            <div class="spec-key">Operating Hours</div>
                            <div class="spec-val mono"><%= safe(res.getOperatingHours()) %></div>
                        </div>
                        <div class="spec-item">
                            <div class="spec-key">Faculty</div>
                            <div class="spec-val"><%= safe(res.getFaculty()) %></div>
                        </div>
                        <div class="spec-item">
                            <div class="spec-key">Department</div>
                            <div class="spec-val"><%= safe(res.getDepartment()) %></div>
                        </div>
                    </div>

                    <hr class="section-divider">

                    <!-- Type-Specific Fields -->
                    <% if (res instanceof LaboratoryResource) {
                        LaboratoryResource lab = (LaboratoryResource) res; %>
                        <span class="section-label">Laboratory Details</span>
                        <h3>Laboratory configuration</h3>
                        <div class="spec-grid">
                            <div class="spec-item">
                                <div class="spec-key">Lab Number</div>
                                <div class="spec-val mono"><%= safe(lab.getLabNumber()) %></div>
                            </div>
                            <div class="spec-item">
                                <div class="spec-key">Lab Supervisor</div>
                                <div class="spec-val"><%= safe(lab.getLabSupervisor()) %></div>
                            </div>
                            <div class="spec-item">
                                <div class="spec-key">Available Workstations</div>
                                <div class="spec-val"><%= lab.getAvailableWorkstations() != null ? lab.getAvailableWorkstations() + " workstations" : "—" %></div>
                            </div>
                            <div class="spec-item col-span-full">
                                <div class="spec-key">Supported Activities</div>
                                <div class="spec-val"><%= safe(lab.getSupportedActivities()) %></div>
                            </div>
                        </div>
                    <% } else if (res instanceof ComputerWorkstationResource) {
                        ComputerWorkstationResource ws = (ComputerWorkstationResource) res; %>
                        <span class="section-label">Workstation Details</span>
                        <h3>Hardware and software profile</h3>
                        <div class="spec-grid">
                            <div class="spec-item">
                                <div class="spec-key">Operating System</div>
                                <div class="spec-val"><%= safe(ws.getOperatingSystem()) %></div>
                            </div>
                            <div class="spec-item col-span-full">
                                <div class="spec-key">Computer Specifications</div>
                                <div class="spec-val"><%= safe(ws.getComputerSpecs()) %></div>
                            </div>
                            <div class="spec-item col-span-full">
                                <div class="spec-key">Installed Software</div>
                                <div class="spec-val"><%= safe(ws.getInstalledSoftware()) %></div>
                            </div>
                        </div>
                    <% } else if (res instanceof ScientificEquipmentResource) {
                        ScientificEquipmentResource eq = (ScientificEquipmentResource) res; %>
                        <span class="section-label">Scientific Equipment Details</span>
                        <h3>Instrument profile and safety</h3>
                        <div class="spec-grid">
                            <div class="spec-item">
                                <div class="spec-key">Equipment Model</div>
                                <div class="spec-val"><%= safe(eq.getEquipmentModel()) %></div>
                            </div>
                            <div class="spec-item">
                                <div class="spec-key">Serial Number</div>
                                <div class="spec-val mono"><%= safe(eq.getSerialNumber()) %></div>
                            </div>
                            <div class="spec-item col-span-full">
                                <div class="spec-key">Required Training / Certification</div>
                                <div class="spec-val"><%= safe(eq.getRequiredTraining()) %></div>
                            </div>
                            <div class="spec-item col-span-full">
                                <div class="spec-key">Usage Instructions</div>
                                <div class="spec-val"><%= safe(eq.getUsageInstructions()) %></div>
                            </div>
                        </div>
                    <% } else if (res instanceof MeetingRoomResource) {
                        MeetingRoomResource mr = (MeetingRoomResource) res; %>
                        <span class="section-label">Meeting Room Details</span>
                        <h3>Room capacity and AV facilities</h3>
                        <div class="spec-grid">
                            <div class="spec-item">
                                <div class="spec-key">Room Number</div>
                                <div class="spec-val mono"><%= safe(mr.getRoomNumber()) %></div>
                            </div>
                            <div class="spec-item">
                                <div class="spec-key">Seating Capacity</div>
                                <div class="spec-val"><%= mr.getSeatingCapacity() != null ? mr.getSeatingCapacity() + " seats" : "—" %></div>
                            </div>
                            <div class="spec-item col-span-full">
                                <div class="spec-key">Available Facilities</div>
                                <div class="spec-val"><%= safe(mr.getAvailableFacilities()) %></div>
                            </div>
                        </div>
                    <% } %>
                </div>
            </div>

            <!-- Busy Slots: Upcoming Reservations -->
            <div class="card">
                <div class="card-header">
                    <h3>Reserved and pending time slots</h3>
                    <span class="cell-sub">Check existing slots to avoid scheduling conflicts</span>
                </div>
                <div class="table-scroll">
                    <% if (activeReservations.isEmpty()) { %>
                        <div class="empty-state">
                            <p class="mb-0">No active reservations for this resource. All operating hours are currently open.</p>
                        </div>
                    <% } else { %>
                    <table class="responsive-table">
                        <thead>
                            <tr>
                                <th>Date</th>
                                <th>Time Slot</th>
                                <th>Status</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (Reservation r : activeReservations) { %>
                            <tr>
                                <td class="mono"><%= r.getReservationDate() %></td>
                                <td class="mono"><%= r.getStartTime() %>–<%= r.getEndTime() %></td>
                                <td><span class="badge <%= resStatusBadge(r.getStatus()) %>"><%= formatLabel(r.getStatus()) %></span></td>
                            </tr>
                        <% } %>
                        </tbody>
                    </table>
                    <% } %>
                </div>
            </div>

            <!-- Scheduled Maintenance -->
            <div class="card">
                <div class="card-header">
                    <h3>Scheduled maintenance windows</h3>
                </div>
                <div class="table-scroll">
                    <% if (maintenanceSchedules.isEmpty()) { %>
                        <div class="empty-state">
                            <p class="mb-0">No maintenance is currently scheduled for this resource.</p>
                        </div>
                    <% } else { %>
                    <table class="responsive-table">
                        <thead>
                            <tr>
                                <th>Date</th>
                                <th>Time Window</th>
                                <th>Reason</th>
                                <th>Status</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (MaintenanceSchedule m : maintenanceSchedules) { %>
                            <tr>
                                <td class="mono"><%= m.getMaintenanceDate() %></td>
                                <td class="mono"><%= m.getStartTime() %>–<%= m.getEndTime() %></td>
                                <td class="cell-purpose"><%= ValidationUtil.escapeHtml(m.getReason()) %></td>
                                <td><span class="badge badge-maintenance"><%= formatLabel(m.getStatus()) %></span></td>
                            </tr>
                        <% } %>
                        </tbody>
                    </table>
                    <% } %>
                </div>
            </div>
        </div>

        <!-- Sidebar: Reservation Request Form -->
        <aside class="detail-sidebar">
            <div class="card">
                <div class="card-header">
                    <h2>Request reservation</h2>
                </div>
                <div class="card-body">
                    <% if (!isAvailable) { %>
                        <div class="alert alert-warning mb-0">
                            <span>This resource is currently marked as <strong><%= formatLabel(res.getAvailabilityStatus()) %></strong> and cannot accept new reservations.</span>
                        </div>
                    <% } else { %>
                        <form action="<%= ctx %>/reservations/create" method="post" data-validate-time>
                            <input type="hidden" name="resourceId" value="<%= res.getId() %>">

                            <div class="form-group">
                                <label for="resDate">Reservation Date <span class="required-star">*</span></label>
                                <input type="date" id="resDate" name="reservationDate" min="<%= todayStr %>" value="<%= todayStr %>" required>
                            </div>

                            <div class="form-grid-2 mb-md">
                                <div class="form-group">
                                    <label for="resStart">Start Time <span class="required-star">*</span></label>
                                    <input type="time" id="resStart" name="startTime" value="09:00" required>
                                </div>
                                <div class="form-group">
                                    <label for="resEnd">End Time <span class="required-star">*</span></label>
                                    <input type="time" id="resEnd" name="endTime" value="11:00" required>
                                </div>
                            </div>

                            <div class="field-error hidden mb-sm" data-time-error></div>

                            <% if (res.getOperatingHours() != null && !res.getOperatingHours().isEmpty()) { %>
                                <div class="alert alert-info">
                                    <span>Operating hours: <strong class="mono"><%= ValidationUtil.escapeHtml(res.getOperatingHours()) %></strong></span>
                                </div>
                            <% } %>

                            <div class="form-group">
                                <label for="resPurpose">Purpose of Reservation <span class="required-star">*</span></label>
                                <% if (isFaculty) { %>
                                    <div class="action-group mb-sm">
                                        <button type="button" class="btn btn-sm btn-secondary"
                                                onclick="document.getElementById('resPurpose').value='[Teaching] Course lab session: '">Teaching template</button>
                                        <button type="button" class="btn btn-sm btn-secondary"
                                                onclick="document.getElementById('resPurpose').value='[Research] Funded project experiment: '">Research template</button>
                                    </div>
                                <% } %>
                                <textarea id="resPurpose" name="purpose" required
                                          placeholder="<%= isFaculty ? "Describe teaching course or research activity..." : "Describe coursework, lab assignment, or project..." %>"></textarea>
                            </div>

                            <button type="submit" class="btn btn-primary btn-lg w-full">Submit reservation</button>
                            <p class="form-hint mt-sm">
                                Reservations start as <strong>Pending Approval</strong> and are protected against double booking.
                            </p>
                        </form>
                    <% } %>
                </div>
            </div>
        </aside>
    </div>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
