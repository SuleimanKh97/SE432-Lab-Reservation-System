<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="com.campus.labreservation.model.*" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%!
    private String esc(String s) {
        return s == null ? "" : ValidationUtil.escapeHtml(s);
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

    @SuppressWarnings("unchecked")
    List<Faculty> faculties = (List<Faculty>) request.getAttribute("faculties");
    @SuppressWarnings("unchecked")
    List<Department> departments = (List<Department>) request.getAttribute("departments");
    @SuppressWarnings("unchecked")
    List<ResourceCategory> categories = (List<ResourceCategory>) request.getAttribute("categories");
    String error = (String) request.getAttribute("error");

    String curType = res.getResourceType() != null ? res.getResourceType() : Resource.TYPE_LABORATORY;
    String curFac = res.getFaculty() != null ? res.getFaculty() : "";
    String curDept = res.getDepartment() != null ? res.getDepartment() : "";
    String curCat = res.getCategory() != null ? res.getCategory() : "";

    LaboratoryResource lab = (res instanceof LaboratoryResource) ? (LaboratoryResource) res : null;
    ComputerWorkstationResource ws = (res instanceof ComputerWorkstationResource) ? (ComputerWorkstationResource) res : null;
    ScientificEquipmentResource eq = (res instanceof ScientificEquipmentResource) ? (ScientificEquipmentResource) res : null;
    MeetingRoomResource mr = (res instanceof MeetingRoomResource) ? (MeetingRoomResource) res : null;
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Edit resource — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>Edit resource: <%= esc(res.getName()) %></h1>
            <p>Update facility specifications, availability status, access controls, or resource photo.</p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/resources/detail?id=<%= res.getId() %>" class="btn btn-secondary">View resource</a>
            <a href="<%= ctx %>/resources" class="btn btn-secondary">&larr; Back to catalog</a>
        </div>
    </div>
</div>

<div class="container container-narrow">
    <% if (error != null && !error.trim().isEmpty()) { %>
        <div class="alert alert-error"><%= esc(error) %></div>
    <% } %>

    <div class="card">
        <div class="card-header">
            <h2>Resource configuration</h2>
            <span class="mono cell-sub">ID #<%= res.getId() %></span>
        </div>
        <div class="card-body">
            <form action="<%= ctx %>/resources/edit" method="post" enctype="multipart/form-data">
                <input type="hidden" name="id" value="<%= res.getId() %>">

                <div class="form-grid-2">
                    <div class="form-group">
                        <label for="name">Resource name <span class="required-star">*</span></label>
                        <input type="text" id="name" name="name" value="<%= esc(res.getName()) %>" required>
                    </div>

                    <div class="form-group">
                        <label for="resourceTypeSelect">Resource type <span class="required-star">*</span></label>
                        <select id="resourceTypeSelect" name="resourceType" required>
                            <option value="LABORATORY" <%= Resource.TYPE_LABORATORY.equals(curType) ? "selected" : "" %>>Laboratory</option>
                            <option value="COMPUTER_WORKSTATION" <%= Resource.TYPE_COMPUTER_WORKSTATION.equals(curType) ? "selected" : "" %>>Computer Workstation</option>
                            <option value="SCIENTIFIC_EQUIPMENT" <%= Resource.TYPE_SCIENTIFIC_EQUIPMENT.equals(curType) ? "selected" : "" %>>Scientific Equipment</option>
                            <option value="MEETING_ROOM" <%= Resource.TYPE_MEETING_ROOM.equals(curType) ? "selected" : "" %>>Meeting Room</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="category">Category</label>
                        <% if (categories != null && !categories.isEmpty()) { %>
                        <select id="category" name="category">
                            <option value="">-- Select category --</option>
                            <% for (ResourceCategory c : categories) { %>
                                <option value="<%= esc(c.getName()) %>" <%= c.getName().equals(curCat) ? "selected" : "" %>><%= esc(c.getName()) %></option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="category" name="category" value="<%= esc(curCat) %>">
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="availabilityStatus">Availability status <span class="required-star">*</span></label>
                        <select id="availabilityStatus" name="availabilityStatus" required>
                            <option value="AVAILABLE" <%= Resource.STATUS_AVAILABLE.equals(res.getAvailabilityStatus()) ? "selected" : "" %>>Available</option>
                            <option value="UNAVAILABLE" <%= Resource.STATUS_UNAVAILABLE.equals(res.getAvailabilityStatus()) ? "selected" : "" %>>Unavailable</option>
                            <option value="UNDER_MAINTENANCE" <%= Resource.STATUS_UNDER_MAINTENANCE.equals(res.getAvailabilityStatus()) ? "selected" : "" %>>Under Maintenance</option>
                            <option value="INACTIVE" <%= Resource.STATUS_INACTIVE.equals(res.getAvailabilityStatus()) ? "selected" : "" %>>Inactive</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="editFaculty">Faculty <span class="required-star">*</span></label>
                        <% if (faculties != null && !faculties.isEmpty()) { %>
                        <select id="editFaculty" name="faculty" data-dept-target="editDept" required>
                            <option value="">-- Select faculty --</option>
                            <% for (Faculty f : faculties) { %>
                                <option value="<%= esc(f.getName()) %>" <%= f.getName().equals(curFac) ? "selected" : "" %>><%= esc(f.getName()) %></option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="editFaculty" name="faculty" value="<%= esc(curFac) %>" required>
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="editDept">Department <span class="required-star">*</span></label>
                        <% if (departments != null && !departments.isEmpty()) { %>
                        <select id="editDept" name="department" required>
                            <option value="">-- Select department --</option>
                            <% for (Department d : departments) {
                                String dfac = d.getFacultyName() != null ? d.getFacultyName() : ""; %>
                                <option value="<%= esc(d.getName()) %>" data-faculty="<%= esc(dfac) %>"
                                        <%= d.getName().equals(curDept) ? "selected" : "" %>>
                                    <%= esc(d.getName()) %>
                                </option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="editDept" name="department" value="<%= esc(curDept) %>" required>
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="location">Location / Building <span class="required-star">*</span></label>
                        <input type="text" id="location" name="location" value="<%= esc(res.getLocation()) %>" required>
                    </div>

                    <div class="form-group">
                        <label for="capacity">Capacity</label>
                        <input type="number" id="capacity" name="capacity" min="1"
                               value="<%= res.getCapacity() != null ? res.getCapacity() : "" %>">
                    </div>

                    <div class="form-group">
                        <label for="operatingHours">Operating hours</label>
                        <input type="text" id="operatingHours" name="operatingHours"
                               value="<%= esc(res.getOperatingHours() != null ? res.getOperatingHours() : "08:00-20:00") %>">
                    </div>

                    <div class="form-group">
                        <label>Student access policy</label>
                        <label class="checkbox-row">
                            <span class="uiverse-switch">
                                <input type="checkbox" name="studentAccessible" value="true" <%= res.isStudentAccessible() ? "checked" : "" %>>
                                <span class="uiverse-slider"></span>
                            </span>
                            <span>Accessible and visible to students</span>
                        </label>
                    </div>
                </div>

                <div class="form-group mt-md">
                    <label for="description">Description</label>
                    <textarea id="description" name="description"><%= esc(res.getDescription()) %></textarea>
                </div>

                <!-- Dynamic Type-Specific Fields -->
                <div class="type-fields-box" data-type-section="LABORATORY">
                    <h3>Laboratory details</h3>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label for="labNumber">Lab number</label>
                            <input type="text" id="labNumber" name="labNumber" value="<%= lab != null ? esc(lab.getLabNumber()) : "" %>">
                        </div>
                        <div class="form-group">
                            <label for="labSupervisor">Lab supervisor</label>
                            <input type="text" id="labSupervisor" name="labSupervisor" value="<%= lab != null ? esc(lab.getLabSupervisor()) : "" %>">
                        </div>
                        <div class="form-group">
                            <label for="availableWorkstations">Available workstations</label>
                            <input type="number" id="availableWorkstations" name="availableWorkstations" min="0"
                                   value="<%= (lab != null && lab.getAvailableWorkstations() != null) ? lab.getAvailableWorkstations() : "" %>">
                        </div>
                        <div class="form-group">
                            <label for="supportedActivities">Supported activities</label>
                            <input type="text" id="supportedActivities" name="supportedActivities" value="<%= lab != null ? esc(lab.getSupportedActivities()) : "" %>">
                        </div>
                    </div>
                </div>

                <div class="type-fields-box hidden" data-type-section="COMPUTER_WORKSTATION">
                    <h3>Computer Workstation details</h3>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label for="operatingSystem">Operating system</label>
                            <input type="text" id="operatingSystem" name="operatingSystem" value="<%= ws != null ? esc(ws.getOperatingSystem()) : "" %>">
                        </div>
                        <div class="form-group">
                            <label for="computerSpecs">Computer specifications</label>
                            <input type="text" id="computerSpecs" name="computerSpecs" value="<%= ws != null ? esc(ws.getComputerSpecs()) : "" %>">
                        </div>
                        <div class="form-group col-span-full">
                            <label for="installedSoftware">Installed software</label>
                            <textarea id="installedSoftware" name="installedSoftware"><%= ws != null ? esc(ws.getInstalledSoftware()) : "" %></textarea>
                        </div>
                    </div>
                </div>

                <div class="type-fields-box hidden" data-type-section="SCIENTIFIC_EQUIPMENT">
                    <h3>Scientific Equipment details</h3>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label for="equipmentModel">Equipment model</label>
                            <input type="text" id="equipmentModel" name="equipmentModel" value="<%= eq != null ? esc(eq.getEquipmentModel()) : "" %>">
                        </div>
                        <div class="form-group">
                            <label for="serialNumber">Serial number</label>
                            <input type="text" id="serialNumber" name="serialNumber" value="<%= eq != null ? esc(eq.getSerialNumber()) : "" %>">
                        </div>
                        <div class="form-group col-span-full">
                            <label for="requiredTraining">Required training</label>
                            <input type="text" id="requiredTraining" name="requiredTraining" value="<%= eq != null ? esc(eq.getRequiredTraining()) : "" %>">
                        </div>
                        <div class="form-group col-span-full">
                            <label for="usageInstructions">Usage instructions</label>
                            <textarea id="usageInstructions" name="usageInstructions"><%= eq != null ? esc(eq.getUsageInstructions()) : "" %></textarea>
                        </div>
                    </div>
                </div>

                <div class="type-fields-box hidden" data-type-section="MEETING_ROOM">
                    <h3>Meeting Room details</h3>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label for="roomNumber">Room number</label>
                            <input type="text" id="roomNumber" name="roomNumber" value="<%= mr != null ? esc(mr.getRoomNumber()) : "" %>">
                        </div>
                        <div class="form-group">
                            <label for="seatingCapacity">Seating capacity</label>
                            <input type="number" id="seatingCapacity" name="seatingCapacity" min="1"
                                   value="<%= (mr != null && mr.getSeatingCapacity() != null) ? mr.getSeatingCapacity() : "" %>">
                        </div>
                        <div class="form-group col-span-full">
                            <label for="availableFacilities">Available facilities</label>
                            <input type="text" id="availableFacilities" name="availableFacilities" value="<%= mr != null ? esc(mr.getAvailableFacilities()) : "" %>">
                        </div>
                    </div>
                </div>

                <!-- Image Upload -->
                <div class="form-group">
                    <label for="imageFile">Replace resource image (optional &mdash; max 5 MB)</label>
                    <% if (res.getImagePath() != null && !res.getImagePath().trim().isEmpty()) { %>
                        <div class="mb-sm">
                            <div class="form-hint mb-sm">Current image (retained if no new file is uploaded):</div>
                            <img src="<%= ctx %>/uploads/<%= esc(res.getImagePath()) %>" alt="Current resource image" class="img-preview">
                        </div>
                    <% } %>
                    <input type="file" id="imageFile" name="imageFile" accept="image/jpeg,image/png,image/gif,image/webp"
                           data-image-upload data-error-target="imageError" data-preview-target="imagePreview">
                    <div class="form-hint">Supported formats: JPG, JPEG, PNG, GIF, WEBP. Maximum file size: 5 MB.</div>
                    <div id="imageError" class="field-error hidden"></div>
                    <img id="imagePreview" class="img-preview hidden" alt="New image preview">
                </div>

                <div class="form-actions-end">
                    <a href="<%= ctx %>/resources" class="btn btn-secondary">Cancel</a>
                    <button type="submit" class="btn btn-primary">Save resource changes</button>
                </div>
            </form>
        </div>
    </div>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
