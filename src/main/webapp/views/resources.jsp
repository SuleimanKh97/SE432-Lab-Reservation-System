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
    private String typeCode(String t) {
        if (Resource.TYPE_LABORATORY.equals(t)) return "01 LAB";
        if (Resource.TYPE_COMPUTER_WORKSTATION.equals(t)) return "02 WS";
        if (Resource.TYPE_SCIENTIFIC_EQUIPMENT.equals(t)) return "03 EQP";
        return "04 MTG";
    }
    private String formatLabel(String s) {
        return s == null ? "" : s.replace('_', ' ');
    }
    private String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null ? "" : v.trim();
    }
%>
<%
    String ctx = request.getContextPath();
    User user = (User) session.getAttribute("loggedUser");
    String userRole = (String) session.getAttribute("userRole");
    if (userRole == null && user != null) userRole = user.getRole();
    boolean isSysAdmin = User.ROLE_SYSTEM_ADMIN.equals(userRole);
    boolean isLabAdmin = User.ROLE_LAB_ADMIN.equals(userRole);
    boolean isAdmin = isSysAdmin || isLabAdmin;
    request.setAttribute("activeNav", "resources");

    @SuppressWarnings("unchecked")
    List<Resource> resources = (List<Resource>) request.getAttribute("resources");
    if (resources == null) resources = Collections.emptyList();
    @SuppressWarnings("unchecked")
    List<Faculty> faculties = (List<Faculty>) request.getAttribute("faculties");
    @SuppressWarnings("unchecked")
    List<Department> departments = (List<Department>) request.getAttribute("departments");
    @SuppressWarnings("unchecked")
    List<ResourceCategory> categories = (List<ResourceCategory>) request.getAttribute("categories");

    String success = (String) request.getAttribute("success");
    if (success == null) success = request.getParameter("success");
    String error = (String) request.getAttribute("error");
    if (error == null) error = request.getParameter("error");

    String fName = param(request, "name");
    String fType = param(request, "resourceType");
    String fFaculty = param(request, "faculty");
    String fDepartment = param(request, "department");
    String fLocation = param(request, "location");
    String fStatus = param(request, "availabilityStatus");
    String fDate = param(request, "date");
    String fStart = param(request, "startTime");
    String fEnd = param(request, "endTime");
    String fMinCap = param(request, "minCapacity");
    String fSpecs = param(request, "equipmentSpecs");
    String fCategory = param(request, "category");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Resources catalog — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>University resources catalog</h1>
            <p>Search and filter laboratories, computer workstations, scientific equipment, and meeting rooms across all criteria.</p>
        </div>
        <div class="page-header-actions">
            <% if (isAdmin) { %>
                <a href="<%= ctx %>/resources/add" class="btn btn-primary">Add resource</a>
            <% } %>
            <a href="<%= ctx %>/reservations/my" class="btn btn-secondary">My reservations</a>
        </div>
    </div>
</div>

<div class="container">
    <% if (success != null && !success.isEmpty()) { %>
        <div class="alert alert-success"><%= ValidationUtil.escapeHtml(success) %></div>
    <% } %>
    <% if (error != null && !error.isEmpty()) { %>
        <div class="alert alert-error"><%= ValidationUtil.escapeHtml(error) %></div>
    <% } %>

    <!-- Multi-Criteria Strategy Pattern Search Form -->
    <div class="filter-panel">
        <details class="filter-disclosure" open>
            <summary class="filter-header">
                <div>
                    <span class="section-label">Multi-Criteria Search &amp; Filtering</span>
                    <h2 class="mb-0">Find available resources</h2>
                </div>
                <span class="badge badge-scheduled"><%= resources.size() %> matching resource(s)</span>
            </summary>

            <form action="<%= ctx %>/resources" method="get" data-validate-time>
                <div class="form-grid-4">
                    <div class="form-group">
                        <label for="sName">Resource Name</label>
                        <input type="text" id="sName" name="name" value="<%= ValidationUtil.escapeHtml(fName) %>"
                               placeholder="e.g. Robotics Lab, GPU">
                    </div>

                    <div class="form-group">
                        <label for="sType">Resource Type</label>
                        <select id="sType" name="resourceType">
                            <option value="">All types</option>
                            <option value="LABORATORY" <%= "LABORATORY".equals(fType) ? "selected" : "" %>>Laboratory</option>
                            <option value="COMPUTER_WORKSTATION" <%= "COMPUTER_WORKSTATION".equals(fType) ? "selected" : "" %>>Computer Workstation</option>
                            <option value="SCIENTIFIC_EQUIPMENT" <%= "SCIENTIFIC_EQUIPMENT".equals(fType) ? "selected" : "" %>>Scientific Equipment</option>
                            <option value="MEETING_ROOM" <%= "MEETING_ROOM".equals(fType) ? "selected" : "" %>>Meeting Room</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="sFaculty">Faculty</label>
                        <% if (faculties != null && !faculties.isEmpty()) { %>
                        <select id="sFaculty" name="faculty" data-dept-target="sDept">
                            <option value="">All faculties</option>
                            <% for (Faculty f : faculties) { %>
                                <option value="<%= ValidationUtil.escapeHtml(f.getName()) %>"
                                        <%= f.getName().equals(fFaculty) ? "selected" : "" %>>
                                    <%= ValidationUtil.escapeHtml(f.getName()) %>
                                </option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="sFaculty" name="faculty" value="<%= ValidationUtil.escapeHtml(fFaculty) %>" placeholder="Faculty name">
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="sDept">Department</label>
                        <% if (departments != null && !departments.isEmpty()) { %>
                        <select id="sDept" name="department">
                            <option value="">All departments</option>
                            <% for (Department d : departments) {
                                String dfac = d.getFacultyName() != null ? d.getFacultyName() : ""; %>
                                <option value="<%= ValidationUtil.escapeHtml(d.getName()) %>"
                                        data-faculty="<%= ValidationUtil.escapeHtml(dfac) %>"
                                        <%= d.getName().equals(fDepartment) ? "selected" : "" %>>
                                    <%= ValidationUtil.escapeHtml(d.getName()) %>
                                </option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="sDept" name="department" value="<%= ValidationUtil.escapeHtml(fDepartment) %>" placeholder="Department">
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="sLocation">Location / Building</label>
                        <input type="text" id="sLocation" name="location" value="<%= ValidationUtil.escapeHtml(fLocation) %>"
                               placeholder="e.g. Engineering Bldg, Floor 2">
                    </div>

                    <div class="form-group">
                        <label for="sStatus">Availability Status</label>
                        <select id="sStatus" name="availabilityStatus">
                            <option value="">Any status</option>
                            <option value="AVAILABLE" <%= "AVAILABLE".equals(fStatus) ? "selected" : "" %>>Available</option>
                            <option value="UNAVAILABLE" <%= "UNAVAILABLE".equals(fStatus) ? "selected" : "" %>>Unavailable</option>
                            <option value="UNDER_MAINTENANCE" <%= "UNDER_MAINTENANCE".equals(fStatus) ? "selected" : "" %>>Under Maintenance</option>
                            <% if (!User.ROLE_STUDENT.equals(userRole)) { %>
                            <option value="INACTIVE" <%= "INACTIVE".equals(fStatus) ? "selected" : "" %>>Inactive</option>
                            <% } %>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="sMinCap">Minimum Capacity</label>
                        <input type="number" id="sMinCap" name="minCapacity" min="1"
                               value="<%= ValidationUtil.escapeHtml(fMinCap) %>" placeholder="e.g. 10">
                    </div>

                    <div class="form-group">
                        <label for="sCategory">Category</label>
                        <% if (categories != null && !categories.isEmpty()) { %>
                        <select id="sCategory" name="category">
                            <option value="">All categories</option>
                            <% for (ResourceCategory cat : categories) { %>
                                <option value="<%= ValidationUtil.escapeHtml(cat.getName()) %>"
                                        <%= cat.getName().equals(fCategory) ? "selected" : "" %>>
                                    <%= ValidationUtil.escapeHtml(cat.getName()) %>
                                </option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="sCategory" name="category" value="<%= ValidationUtil.escapeHtml(fCategory) %>" placeholder="Category">
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="sSpecs">Equipment Specs / Software / OS</label>
                        <input type="text" id="sSpecs" name="equipmentSpecs" value="<%= ValidationUtil.escapeHtml(fSpecs) %>"
                               placeholder="e.g. RTX, MATLAB, Linux, Projector">
                    </div>

                    <div class="form-group">
                        <label for="sDate">Available on Date</label>
                        <input type="date" id="sDate" name="date" value="<%= ValidationUtil.escapeHtml(fDate) %>">
                    </div>

                    <div class="form-group">
                        <label for="sStart">Start Time</label>
                        <input type="time" id="sStart" name="startTime" value="<%= ValidationUtil.escapeHtml(fStart) %>">
                    </div>

                    <div class="form-group">
                        <label for="sEnd">End Time</label>
                        <input type="time" id="sEnd" name="endTime" value="<%= ValidationUtil.escapeHtml(fEnd) %>">
                    </div>
                </div>

                <div class="field-error hidden mt-sm" data-time-error></div>

                <div class="filter-actions">
                    <button type="submit" class="btn btn-primary">Apply search filters</button>
                    <a href="<%= ctx %>/resources" class="btn btn-secondary">Clear filters</a>
                    <span class="form-hint mb-0">Combine multiple criteria including live date and time slot conflict checking.</span>
                </div>
            </form>
        </details>
    </div>

    <!-- Results Grid -->
    <% if (resources.isEmpty()) { %>
        <div class="card">
            <div class="empty-state">
                <h3>No matching resources found</h3>
                <p>No resources match the current filters. Clear filters or select another date and time window.</p>
                <a href="<%= ctx %>/resources" class="btn btn-secondary">Clear all filters</a>
            </div>
        </div>
    <% } else { %>
        <div class="resource-grid">
            <% for (Resource res : resources) {
                boolean resAvailable = Resource.STATUS_AVAILABLE.equals(res.getAvailabilityStatus());
                boolean canManage = isSysAdmin || (isLabAdmin && user != null && (
                        (res.getManagedByLabAdminId() != null && res.getManagedByLabAdminId().intValue() == user.getId()) ||
                        (user.getDepartment() != null && res.getDepartment() != null && user.getDepartment().equalsIgnoreCase(res.getDepartment()))
                ));
            %>
            <div class="resource-card">
                <div class="resource-thumb">
                    <% if (res.getImagePath() != null && !res.getImagePath().trim().isEmpty()) { %>
                        <img src="<%= ctx %>/uploads/<%= ValidationUtil.escapeHtml(res.getImagePath()) %>"
                             alt="<%= ValidationUtil.escapeHtml(res.getName()) %>">
                    <% } else { %>
                        <div class="resource-thumb-fallback">
                            <span class="resource-thumb-code"><%= typeCode(res.getResourceType()) %></span>
                            <span class="resource-thumb-sub"><%= formatLabel(res.getResourceType()) %></span>
                        </div>
                    <% } %>
                    <div class="resource-thumb-badges">
                        <span class="badge <%= typeBadge(res.getResourceType()) %>"><%= formatLabel(res.getResourceType()) %></span>
                        <span class="badge <%= availBadge(res.getAvailabilityStatus()) %>"><% if (resAvailable) { %><span class="uiverse-pulse"></span><% } %><%= formatLabel(res.getAvailabilityStatus()) %></span>
                    </div>
                </div>

                <div class="resource-card-body">
                    <div class="resource-title"><%= ValidationUtil.escapeHtml(res.getName()) %></div>

                    <div class="resource-meta">
                        <% if (res.getLocation() != null && !res.getLocation().isEmpty()) { %>
                            <span><strong>Location:</strong> <%= ValidationUtil.escapeHtml(res.getLocation()) %></span>
                        <% } %>
                        <% if (res.getCapacity() != null) { %>
                            <span><strong>Capacity:</strong> <%= res.getCapacity() %></span>
                        <% } %>
                    </div>

                    <div class="resource-meta">
                        <% if (res.getFaculty() != null && !res.getFaculty().isEmpty()) { %>
                            <span><%= ValidationUtil.escapeHtml(res.getFaculty()) %></span>
                        <% } %>
                        <% if (res.getDepartment() != null && !res.getDepartment().isEmpty()) { %>
                            <span>&bull; <%= ValidationUtil.escapeHtml(res.getDepartment()) %></span>
                        <% } %>
                    </div>

                    <div class="resource-meta">
                        <span class="mono">Hours: <%= ValidationUtil.escapeHtml(res.getOperatingHours() != null ? res.getOperatingHours() : "08:00-20:00") %></span>
                        <% if (!res.isStudentAccessible()) { %>
                            <span class="badge badge-role-faculty">Faculty / Admin Only</span>
                        <% } %>
                    </div>

                    <% if (res.getSpecificSummary() != null && !res.getSpecificSummary().trim().isEmpty()) { %>
                        <div class="resource-summary"><%= ValidationUtil.escapeHtml(res.getSpecificSummary()) %></div>
                    <% } %>
                </div>

                <div class="resource-card-footer">
                    <a href="<%= ctx %>/resources/detail?id=<%= res.getId() %>" class="btn btn-sm btn-primary">
                        <%= resAvailable ? "Reserve resource" : "View details" %>
                    </a>

                    <% if (canManage) { %>
                    <div class="action-group">
                        <a href="<%= ctx %>/resources/edit?id=<%= res.getId() %>" class="btn btn-sm btn-secondary">Edit</a>
                        <a href="<%= ctx %>/resources/history?id=<%= res.getId() %>" class="btn btn-sm btn-secondary">History</a>
                        <form action="<%= ctx %>/resources/delete" method="post" class="inline-form-inline"
                              onsubmit="return confirm('Delete this resource and all associated records?');">
                            <input type="hidden" name="id" value="<%= res.getId() %>">
                            <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                        </form>
                    </div>
                    <% } %>
                </div>

                <% if (canManage) { %>
                <div class="status-bar">
                    <form action="<%= ctx %>/resources/status" method="post">
                        <input type="hidden" name="id" value="<%= res.getId() %>">
                        <select name="availabilityStatus" aria-label="Change availability status for <%= ValidationUtil.escapeHtml(res.getName()) %>">
                            <option value="AVAILABLE" <%= Resource.STATUS_AVAILABLE.equals(res.getAvailabilityStatus()) ? "selected" : "" %>>Available</option>
                            <option value="UNAVAILABLE" <%= Resource.STATUS_UNAVAILABLE.equals(res.getAvailabilityStatus()) ? "selected" : "" %>>Unavailable</option>
                            <option value="UNDER_MAINTENANCE" <%= Resource.STATUS_UNDER_MAINTENANCE.equals(res.getAvailabilityStatus()) ? "selected" : "" %>>Under Maintenance</option>
                            <option value="INACTIVE" <%= Resource.STATUS_INACTIVE.equals(res.getAvailabilityStatus()) ? "selected" : "" %>>Inactive</option>
                        </select>
                        <button type="submit" class="btn btn-sm btn-secondary">Update status</button>
                    </form>
                </div>
                <% } %>
            </div>
            <% } %>
        </div>
    <% } %>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
