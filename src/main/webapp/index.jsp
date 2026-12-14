<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%
    if (session != null && session.getAttribute("loggedUser") != null) {
        response.sendRedirect(request.getContextPath() + "/home");
        return;
    }
    String ctx = request.getContextPath();
    request.setAttribute("metaTitle", "UniLab Reserve — Campus Lab Reservation System");
    request.setAttribute("metaDescription", "Official university portal for reserving laboratories, GPU workstations, scientific equipment, and research meeting rooms.");
%><!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>UniLab Reserve — University Laboratory &amp; Equipment Reservation System</title>
    <jsp:include page="/views/includes/meta.jsp"/>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body class="landing-body">

<div class="landing-nav-wrap">
    <header class="landing-nav">
        <a href="<%= ctx %>/" class="navbar-brand">
            <span class="brand-mark"><img src="<%= ctx %>/images/logo.svg?v=2" alt="UniLab Reserve logo" class="brand-mark-logo" width="36" height="36"></span>
            <span class="brand-stack">
                <span>UniLab Reserve</span>
                <span class="brand-sub">University Facilities Registry</span>
            </span>
        </a>
        <nav class="action-group" aria-label="Account actions">
            <a href="<%= ctx %>/login" class="btn btn-secondary">Sign in</a>
            <a href="<%= ctx %>/register" class="btn btn-primary">Create account</a>
        </nav>
    </header>
</div>

<main>
    <section class="landing-hero">
        <div>
            <div class="landing-folio-bar">
                <span class="landing-folio-num">00</span>
                <span class="landing-folio-meta">University Laboratories, Equipment &amp; Academic Spaces</span>
            </div>
            <h1>University laboratory and facility reservation system</h1>
            <p>
                Search available university laboratories, computer workstations, scientific equipment, and
                meeting rooms by faculty, department, specifications, capacity, and live schedule availability.
                Submit reservation requests online with transactional conflict protection and approval tracking.
            </p>
            <div class="landing-cta">
                <a href="<%= ctx %>/login" class="btn btn-primary btn-lg">Sign in to portal</a>
                <a href="<%= ctx %>/register" class="btn btn-secondary btn-lg">Register as student or faculty</a>
            </div>
        </div>

        <div class="landing-cards">
            <div class="landing-feature">
                <span class="landing-feature-index">01</span>
                <span class="landing-feature-tag">Resource Type</span>
                <h3>University laboratories</h3>
                <p>Inspect laboratory numbers, assigned supervisors, available workstations, and supported coursework or research activities.</p>
            </div>
            <div class="landing-feature">
                <span class="landing-feature-index">02</span>
                <span class="landing-feature-tag">Resource Type</span>
                <h3>Computer workstations</h3>
                <p>Filter machines by CPU and GPU specifications, operating system, and installed engineering or research software.</p>
            </div>
            <div class="landing-feature">
                <span class="landing-feature-index">03</span>
                <span class="landing-feature-tag">Resource Type</span>
                <h3>Scientific equipment</h3>
                <p>Review instrument models, serial numbers, usage instructions, and required training before reserving time.</p>
            </div>
            <div class="landing-feature">
                <span class="landing-feature-index">04</span>
                <span class="landing-feature-tag">Resource Type</span>
                <h3>Meeting rooms</h3>
                <p>Locate academic rooms by room number, seating capacity, AV facilities, and open schedule windows.</p>
            </div>
        </div>
    </section>

    <section class="landing-specs-strip" aria-label="System capabilities">
        <div class="landing-spec-cell">
            <strong>Conflict-free scheduling</strong>
            <span>Transactional locking prevents overlapping reservations and blocks scheduled maintenance windows.</span>
        </div>
        <div class="landing-spec-cell">
            <strong>Multi-criteria filtering</strong>
            <span>Combine name, type, faculty, department, location, status, capacity, specs, and date or time filters.</span>
        </div>
        <div class="landing-spec-cell">
            <strong>Role-based access</strong>
            <span>Dedicated workspaces for Students, Faculty, Lab Admins, and System Admins.</span>
        </div>
        <div class="landing-spec-cell">
            <strong>Approval audit history</strong>
            <span>Every submission, approval, rejection reason, cancellation, and completion is logged per reservation.</span>
        </div>
    </section>
</main>

</body>
</html>
