<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="com.campus.labreservation.model.*" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%
    String ctx = request.getContextPath();
    request.setAttribute("activeNav", "resources");

    @SuppressWarnings("unchecked")
    List<Faculty> faculties = (List<Faculty>) request.getAttribute("faculties");
    @SuppressWarnings("unchecked")
    List<Department> departments = (List<Department>) request.getAttribute("departments");
    @SuppressWarnings("unchecked")
    List<ResourceCategory> categories = (List<ResourceCategory>) request.getAttribute("categories");
    String error = (String) request.getAttribute("error");

    String selectedType = request.getParameter("resourceType");
    if (selectedType == null || selectedType.isEmpty()) selectedType = Resource.TYPE_LABORATORY;
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Add resource — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>Add university resource</h1>
            <p>Register a laboratory, computer workstation, scientific equipment unit, or meeting room.</p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/resources" class="btn btn-secondary">&larr; Back to catalog</a>
        </div>
    </div>
</div>

<div class="container container-narrow">
    <% if (error != null && !error.trim().isEmpty()) { %>
        <div class="alert alert-error"><%= ValidationUtil.escapeHtml(error) %></div>
    <% } %>

    <div class="card">
        <div class="card-header">
            <h2>Resource details</h2>
            <span class="cell-sub">Fields marked <span class="required-star">*</span> are required</span>
        </div>
        <div class="card-body">
            <form action="<%= ctx %>/resources/add" method="post" enctype="multipart/form-data">
                <div class="form-grid-2">
                    <div class="form-group">
                        <label for="name">Resource name <span class="required-star">*</span></label>
                        <input type="text" id="name" name="name" required placeholder="e.g. Robotics &amp; Automation Lab">
                    </div>

                    <div class="form-group">
                        <label for="resourceTypeSelect">Resource type <span class="required-star">*</span></label>
                        <select id="resourceTypeSelect" name="resourceType" required>
                            <option value="LABORATORY" <%= "LABORATORY".equals(selectedType) ? "selected" : "" %>>Laboratory</option>
                            <option value="COMPUTER_WORKSTATION" <%= "COMPUTER_WORKSTATION".equals(selectedType) ? "selected" : "" %>>Computer Workstation</option>
                            <option value="SCIENTIFIC_EQUIPMENT" <%= "SCIENTIFIC_EQUIPMENT".equals(selectedType) ? "selected" : "" %>>Scientific Equipment</option>
                            <option value="MEETING_ROOM" <%= "MEETING_ROOM".equals(selectedType) ? "selected" : "" %>>Meeting Room</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="category">Category</label>
                        <% if (categories != null && !categories.isEmpty()) { %>
                        <select id="category" name="category">
                            <option value="">-- Select category --</option>
                            <% for (ResourceCategory c : categories) { %>
                                <option value="<%= ValidationUtil.escapeHtml(c.getName()) %>"><%= ValidationUtil.escapeHtml(c.getName()) %></option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="category" name="category" placeholder="e.g. Computing &amp; AI">
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="availabilityStatus">Availability status <span class="required-star">*</span></label>
                        <select id="availabilityStatus" name="availabilityStatus" required>
                            <option value="AVAILABLE" selected>Available</option>
                            <option value="UNAVAILABLE">Unavailable</option>
                            <option value="UNDER_MAINTENANCE">Under Maintenance</option>
                            <option value="INACTIVE">Inactive</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="addFaculty">Faculty <span class="required-star">*</span></label>
                        <% if (faculties != null && !faculties.isEmpty()) { %>
                        <select id="addFaculty" name="faculty" data-dept-target="addDept" required>
                            <option value="">-- Select faculty --</option>
                            <% for (Faculty f : faculties) { %>
                                <option value="<%= ValidationUtil.escapeHtml(f.getName()) %>"><%= ValidationUtil.escapeHtml(f.getName()) %></option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="addFaculty" name="faculty" required placeholder="e.g. Faculty of Engineering">
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="addDept">Department <span class="required-star">*</span></label>
                        <% if (departments != null && !departments.isEmpty()) { %>
                        <select id="addDept" name="department" required>
                            <option value="">-- Select department --</option>
                            <% for (Department d : departments) {
                                String dfac = d.getFacultyName() != null ? d.getFacultyName() : ""; %>
                                <option value="<%= ValidationUtil.escapeHtml(d.getName()) %>" data-faculty="<%= ValidationUtil.escapeHtml(dfac) %>">
                                    <%= ValidationUtil.escapeHtml(d.getName()) %>
                                </option>
                            <% } %>
                        </select>
                        <% } else { %>
                        <input type="text" id="addDept" name="department" required placeholder="e.g. Software Engineering">
                        <% } %>
                    </div>

                    <div class="form-group">
                        <label for="location">Location / Building <span class="required-star">*</span></label>
                        <input type="text" id="location" name="location" required placeholder="e.g. Engineering Building, Floor 3, Wing B">
                    </div>

                    <div class="form-group">
                        <label for="capacity">Capacity</label>
                        <input type="number" id="capacity" name="capacity" min="1" placeholder="e.g. 24">
                    </div>

                    <div class="form-group">
                        <label for="operatingHours">Operating hours</label>
                        <input type="text" id="operatingHours" name="operatingHours" value="08:00-20:00" placeholder="HH:mm-HH:mm">
                        <div class="form-hint">24-hour format: 08:00-20:00</div>
                    </div>

                    <div class="form-group">
                        <label>Student access policy</label>
                        <label class="checkbox-row">
                            <span class="uiverse-switch">
                                <input type="checkbox" name="studentAccessible" value="true" checked>
                                <span class="uiverse-slider"></span>
                            </span>
                            <span>Accessible and visible to students</span>
                        </label>
                    </div>
                </div>

                <div class="form-group mt-md">
                    <label for="description">Description</label>
                    <textarea id="description" name="description" placeholder="Describe this resource, usage policies, and intended academic activities."></textarea>
                </div>

                <!-- Dynamic Type-Specific Sections -->
                <div class="type-fields-box" data-type-section="LABORATORY">
                    <h3>Laboratory details</h3>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label for="labNumber">Lab number</label>
                            <input type="text" id="labNumber" name="labNumber" placeholder="e.g. LAB-304">
                        </div>
                        <div class="form-group">
                            <label for="labSupervisor">Lab supervisor</label>
                            <input type="text" id="labSupervisor" name="labSupervisor" placeholder="e.g. Dr. Tariq Mansour">
                        </div>
                        <div class="form-group">
                            <label for="availableWorkstations">Available workstations</label>
                            <input type="number" id="availableWorkstations" name="availableWorkstations" min="0" placeholder="e.g. 20">
                        </div>
                        <div class="form-group">
                            <label for="supportedActivities">Supported activities</label>
                            <input type="text" id="supportedActivities" name="supportedActivities" placeholder="e.g. Embedded Systems, Robotics, PCB Testing">
                        </div>
                    </div>
                </div>

                <div class="type-fields-box hidden" data-type-section="COMPUTER_WORKSTATION">
                    <h3>Computer Workstation details</h3>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label for="operatingSystem">Operating system</label>
                            <input type="text" id="operatingSystem" name="operatingSystem" placeholder="e.g. Ubuntu 22.04 LTS / Windows 11 Pro">
                        </div>
                        <div class="form-group">
                            <label for="computerSpecs">Computer specifications</label>
                            <input type="text" id="computerSpecs" name="computerSpecs" placeholder="e.g. Intel i9, 64GB RAM, NVIDIA RTX 4090">
                        </div>
                        <div class="form-group col-span-full">
                            <label for="installedSoftware">Installed software</label>
                            <textarea id="installedSoftware" name="installedSoftware" placeholder="e.g. MATLAB, PyTorch, CUDA 12, Docker, AutoCAD"></textarea>
                        </div>
                    </div>
                </div>

                <div class="type-fields-box hidden" data-type-section="SCIENTIFIC_EQUIPMENT">
                    <h3>Scientific Equipment details</h3>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label for="equipmentModel">Equipment model</label>
                            <input type="text" id="equipmentModel" name="equipmentModel" placeholder="e.g. Agilent 7890B GC-MS">
                        </div>
                        <div class="form-group">
                            <label for="serialNumber">Serial number</label>
                            <input type="text" id="serialNumber" name="serialNumber" placeholder="e.g. SN-AGL-90241">
                        </div>
                        <div class="form-group col-span-full">
                            <label for="requiredTraining">Required training</label>
                            <input type="text" id="requiredTraining" name="requiredTraining" placeholder="e.g. Level 2 Lab Safety &amp; Spectrometer Certification">
                        </div>
                        <div class="form-group col-span-full">
                            <label for="usageInstructions">Usage instructions</label>
                            <textarea id="usageInstructions" name="usageInstructions" placeholder="Calibration, startup, and shutdown instructions."></textarea>
                        </div>
                    </div>
                </div>

                <div class="type-fields-box hidden" data-type-section="MEETING_ROOM">
                    <h3>Meeting Room details</h3>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label for="roomNumber">Room number</label>
                            <input type="text" id="roomNumber" name="roomNumber" placeholder="e.g. CONF-201">
                        </div>
                        <div class="form-group">
                            <label for="seatingCapacity">Seating capacity</label>
                            <input type="number" id="seatingCapacity" name="seatingCapacity" min="1" placeholder="e.g. 16">
                        </div>
                        <div class="form-group col-span-full">
                            <label for="availableFacilities">Available facilities</label>
                            <input type="text" id="availableFacilities" name="availableFacilities" placeholder="e.g. 4K Projector, Smart Whiteboard, Video Conferencing">
                        </div>
                    </div>
                </div>

                <!-- Image Upload -->
                <div class="form-group">
                    <label for="imageFile">Resource image (optional &mdash; max 5 MB)</label>
                    <input type="file" id="imageFile" name="imageFile" accept="image/jpeg,image/png,image/gif,image/webp"
                           data-image-upload data-error-target="imageError" data-preview-target="imagePreview">
                    <div class="form-hint">Supported formats: JPG, JPEG, PNG, GIF, WEBP. Maximum file size: 5 MB.</div>
                    <div id="imageError" class="field-error hidden"></div>
                    <img id="imagePreview" class="img-preview hidden" alt="Image preview">
                </div>

                <div class="form-actions-end">
                    <a href="<%= ctx %>/resources" class="btn btn-secondary">Cancel</a>
                    <button type="submit" class="btn btn-primary">Save resource</button>
                </div>
            </form>
        </div>
    </div>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
