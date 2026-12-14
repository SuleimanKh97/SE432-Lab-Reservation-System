<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="com.campus.labreservation.model.*" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%
    String ctx = request.getContextPath();
    request.setAttribute("activeNav", "admin-settings");

    @SuppressWarnings("unchecked")
    List<Faculty> faculties = (List<Faculty>) request.getAttribute("faculties");
    if (faculties == null) faculties = Collections.emptyList();
    @SuppressWarnings("unchecked")
    List<Department> departments = (List<Department>) request.getAttribute("departments");
    if (departments == null) departments = Collections.emptyList();
    @SuppressWarnings("unchecked")
    List<ResourceCategory> categories = (List<ResourceCategory>) request.getAttribute("categories");
    if (categories == null) categories = Collections.emptyList();
    @SuppressWarnings("unchecked")
    List<SystemSetting> settings = (List<SystemSetting>) request.getAttribute("settings");
    if (settings == null) settings = Collections.emptyList();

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
    <title>System settings — UniLab Reserve</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body>

<jsp:include page="/views/includes/navbar.jsp"/>

<div class="page-header">
    <div class="page-header-inner">
        <div>
            <h1>System configuration and academic structure</h1>
            <p>Manage faculties, departments, resource categories, and institution-wide reservation policies.</p>
        </div>
        <div class="page-header-actions">
            <a href="<%= ctx %>/admin/home" class="btn btn-secondary">&larr; Admin dashboard</a>
            <a href="<%= ctx %>/admin/users" class="btn btn-primary">Manage users</a>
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

    <div class="card">
        <div class="card-body">
            <div class="tabs-nav" data-tabs>
                <button type="button" class="tab-btn active" data-tab="faculties">Faculties (<%= faculties.size() %>)</button>
                <button type="button" class="tab-btn" data-tab="departments">Departments (<%= departments.size() %>)</button>
                <button type="button" class="tab-btn" data-tab="categories">Resource categories (<%= categories.size() %>)</button>
                <button type="button" class="tab-btn" data-tab="system">System settings (<%= settings.size() %>)</button>
            </div>

            <!-- Faculties Tab -->
            <div class="tab-panel active" data-tab-panel="faculties">
                <form action="<%= ctx %>/admin/settings" method="post" class="inline-form mb-md">
                    <input type="hidden" name="action" value="addFaculty">
                    <input type="text" name="name" aria-label="New faculty name" placeholder="New faculty name (e.g. Faculty of Medicine)" required>
                    <button type="submit" class="btn btn-primary">+ Add faculty</button>
                </form>

                <div class="table-scroll">
                    <table class="responsive-table">
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>Faculty Name</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% if (faculties.isEmpty()) { %>
                            <tr><td colspan="3" class="cell-sub">No faculties configured yet.</td></tr>
                        <% } else { for (Faculty f : faculties) { %>
                            <tr>
                                <td class="mono">#<%= f.getId() %></td>
                                <td><strong><%= ValidationUtil.escapeHtml(f.getName()) %></strong></td>
                                <td>
                                    <form action="<%= ctx %>/admin/settings" method="post" class="inline-form-inline"
                                          onsubmit="return confirm('Delete faculty <%= ValidationUtil.escapeHtml(f.getName()) %>?');">
                                        <input type="hidden" name="action" value="deleteFaculty">
                                        <input type="hidden" name="id" value="<%= f.getId() %>">
                                        <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                                    </form>
                                </td>
                            </tr>
                        <% } } %>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- Departments Tab -->
            <div class="tab-panel" data-tab-panel="departments">
                <form action="<%= ctx %>/admin/settings" method="post" class="mb-md">
                    <input type="hidden" name="action" value="addDepartment">
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label for="deptFacultyId">Parent faculty <span class="required-star">*</span></label>
                            <select id="deptFacultyId" name="facultyId" required>
                                <option value="">-- Select faculty --</option>
                                <% for (Faculty f : faculties) { %>
                                    <option value="<%= f.getId() %>"><%= ValidationUtil.escapeHtml(f.getName()) %></option>
                                <% } %>
                            </select>
                        </div>
                        <div class="form-group">
                            <label for="deptName">Department name <span class="required-star">*</span></label>
                            <input type="text" id="deptName" name="name" placeholder="e.g. Biomedical Engineering" required>
                        </div>
                    </div>
                    <div class="form-actions-end">
                        <button type="submit" class="btn btn-primary">+ Add department</button>
                    </div>
                </form>

                <div class="table-scroll">
                    <table class="responsive-table">
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>Department</th>
                                <th>Faculty</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% if (departments.isEmpty()) { %>
                            <tr><td colspan="4" class="cell-sub">No departments configured yet.</td></tr>
                        <% } else { for (Department d : departments) { %>
                            <tr>
                                <td class="mono">#<%= d.getId() %></td>
                                <td><strong><%= ValidationUtil.escapeHtml(d.getName()) %></strong></td>
                                <td><%= ValidationUtil.escapeHtml(d.getFacultyName() != null ? d.getFacultyName() : "Faculty #" + d.getFacultyId()) %></td>
                                <td>
                                    <form action="<%= ctx %>/admin/settings" method="post" class="inline-form-inline"
                                          onsubmit="return confirm('Delete department <%= ValidationUtil.escapeHtml(d.getName()) %>?');">
                                        <input type="hidden" name="action" value="deleteDepartment">
                                        <input type="hidden" name="id" value="<%= d.getId() %>">
                                        <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                                    </form>
                                </td>
                            </tr>
                        <% } } %>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- Resource Categories Tab -->
            <div class="tab-panel" data-tab-panel="categories">
                <form action="<%= ctx %>/admin/settings" method="post" class="mb-md">
                    <input type="hidden" name="action" value="addCategory">
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label for="catName">Category name <span class="required-star">*</span></label>
                            <input type="text" id="catName" name="name" placeholder="e.g. Cleanroom Instrumentation" required>
                        </div>
                        <div class="form-group">
                            <label for="catDesc">Description</label>
                            <input type="text" id="catDesc" name="description" placeholder="Short description of category">
                        </div>
                    </div>
                    <div class="form-actions-end">
                        <button type="submit" class="btn btn-primary">+ Add category</button>
                    </div>
                </form>

                <div class="table-scroll">
                    <table class="responsive-table">
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>Category Name</th>
                                <th>Description</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% if (categories.isEmpty()) { %>
                            <tr><td colspan="4" class="cell-sub">No resource categories configured yet.</td></tr>
                        <% } else { for (ResourceCategory c : categories) { %>
                            <tr>
                                <td class="mono">#<%= c.getId() %></td>
                                <td><strong><%= ValidationUtil.escapeHtml(c.getName()) %></strong></td>
                                <td><%= ValidationUtil.escapeHtml(c.getDescription() != null ? c.getDescription() : "—") %></td>
                                <td>
                                    <form action="<%= ctx %>/admin/settings" method="post" class="inline-form-inline"
                                          onsubmit="return confirm('Delete category <%= ValidationUtil.escapeHtml(c.getName()) %>?');">
                                        <input type="hidden" name="action" value="deleteCategory">
                                        <input type="hidden" name="id" value="<%= c.getId() %>">
                                        <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                                    </form>
                                </td>
                            </tr>
                        <% } } %>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- System Settings Tab -->
            <div class="tab-panel" data-tab-panel="system">
                <form action="<%= ctx %>/admin/settings" method="post" class="mb-md">
                    <input type="hidden" name="action" value="saveSetting">
                    <div class="form-grid-3">
                        <div class="form-group">
                            <label for="setKey">Setting key <span class="required-star">*</span></label>
                            <input type="text" id="setKey" name="settingKey" placeholder="e.g. max_reservation_hours" required>
                        </div>
                        <div class="form-group">
                            <label for="setVal">Value <span class="required-star">*</span></label>
                            <input type="text" id="setVal" name="settingValue" placeholder="e.g. 4" required>
                        </div>
                        <div class="form-group">
                            <label for="setDesc">Description</label>
                            <input type="text" id="setDesc" name="description" placeholder="Policy description">
                        </div>
                    </div>
                    <div class="form-actions-end">
                        <button type="submit" class="btn btn-primary">Save setting</button>
                    </div>
                </form>

                <div class="table-scroll">
                    <table class="responsive-table">
                        <thead>
                            <tr>
                                <th>Key</th>
                                <th>Value</th>
                                <th>Description</th>
                                <th>Status</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% if (settings.isEmpty()) { %>
                            <tr><td colspan="4" class="cell-sub">No system settings configured yet.</td></tr>
                        <% } else { for (SystemSetting s : settings) { %>
                            <tr>
                                <td class="mono"><strong><%= ValidationUtil.escapeHtml(s.getSettingKey()) %></strong></td>
                                <td>
                                    <form action="<%= ctx %>/admin/settings" method="post" class="inline-form-compact">
                                        <input type="hidden" name="action" value="saveSetting">
                                        <input type="hidden" name="settingKey" value="<%= ValidationUtil.escapeHtml(s.getSettingKey()) %>">
                                        <input type="hidden" name="description" value="<%= ValidationUtil.escapeHtml(s.getDescription() != null ? s.getDescription() : "") %>">
                                        <input type="text" name="settingValue" aria-label="Value for <%= ValidationUtil.escapeHtml(s.getSettingKey()) %>"
                                               value="<%= ValidationUtil.escapeHtml(s.getSettingValue()) %>">
                                        <button type="submit" class="btn btn-sm btn-secondary">Save value</button>
                                    </form>
                                </td>
                                <td class="cell-sub"><%= ValidationUtil.escapeHtml(s.getDescription() != null ? s.getDescription() : "—") %></td>
                                <td><span class="badge badge-active">Active</span></td>
                            </tr>
                        <% } } %>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
