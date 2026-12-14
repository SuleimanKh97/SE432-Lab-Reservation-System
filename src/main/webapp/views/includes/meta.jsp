<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ page import="com.campus.labreservation.util.ValidationUtil" %>
<%
    String metaScheme = request.getScheme();
    if (metaScheme == null || metaScheme.trim().isEmpty()) {
        metaScheme = "https";
    }
    String metaHost = request.getServerName();
    if (metaHost == null || metaHost.trim().isEmpty()) {
        metaHost = "localhost";
    }
    int metaPort = request.getServerPort();
    String metaCtx = request.getContextPath();
    if (metaCtx == null) {
        metaCtx = "";
    }

    boolean metaDefaultPort = ("http".equalsIgnoreCase(metaScheme) && metaPort == 80)
            || ("https".equalsIgnoreCase(metaScheme) && metaPort == 443)
            || metaPort <= 0;
    String metaBaseUrl = metaScheme + "://" + metaHost + (metaDefaultPort ? "" : ":" + metaPort) + metaCtx;

    // Prefer original forwarded URI (e.g. /login, /register) over internal /views/*.jsp path
    String metaForwardUri = (String) request.getAttribute("javax.servlet.forward.request_uri");
    String metaRawUri = (metaForwardUri != null && !metaForwardUri.trim().isEmpty())
            ? metaForwardUri
            : request.getRequestURI();

    String metaRelPath = "/";
    if (metaRawUri != null && !metaRawUri.trim().isEmpty()) {
        String metaStripped = (!metaCtx.isEmpty() && metaRawUri.startsWith(metaCtx))
                ? metaRawUri.substring(metaCtx.length())
                : metaRawUri;
        int metaSemiIdx = metaStripped.indexOf(';');
        if (metaSemiIdx >= 0) {
            metaStripped = metaStripped.substring(0, metaSemiIdx);
        }
        if (metaStripped.isEmpty() || "/".equals(metaStripped) || "/index.jsp".equals(metaStripped)) {
            metaRelPath = "/";
        } else {
            metaRelPath = metaStripped.startsWith("/") ? metaStripped : "/" + metaStripped;
        }
    }

    String metaCanonicalUrl = metaBaseUrl + metaRelPath;
    String metaOgImageUrl = metaBaseUrl + "/images/og-preview.png";

    String metaTitleAttr = (String) request.getAttribute("metaTitle");
    String metaTitle = (metaTitleAttr != null && !metaTitleAttr.trim().isEmpty())
            ? metaTitleAttr.trim()
            : "SE432 Lab & Equipment Reservation System";

    String metaDescAttr = (String) request.getAttribute("metaDescription");
    String metaDescription = (metaDescAttr != null && !metaDescAttr.trim().isEmpty())
            ? metaDescAttr.trim()
            : "Official university portal for reserving laboratories, GPU workstations, scientific equipment, and research meeting rooms.";

    String escMetaTitle = ValidationUtil.escapeHtml(metaTitle);
    String escMetaDescription = ValidationUtil.escapeHtml(metaDescription);
    String escMetaCanonicalUrl = ValidationUtil.escapeHtml(metaCanonicalUrl);
    String escMetaOgImageUrl = ValidationUtil.escapeHtml(metaOgImageUrl);
    String escMetaCtx = ValidationUtil.escapeHtml(metaCtx);
%>
    <meta name="description" content="<%= escMetaDescription %>">
    <meta name="application-name" content="SE432 Lab Reservation System">
    <meta name="author" content="SE432 Campus Lab Systems">
    <meta name="theme-color" content="#002FA7">
    <link rel="canonical" href="<%= escMetaCanonicalUrl %>">

    <meta property="og:type" content="website">
    <meta property="og:site_name" content="SE432 Lab Reservation System">
    <meta property="og:title" content="<%= escMetaTitle %>">
    <meta property="og:description" content="<%= escMetaDescription %>">
    <meta property="og:url" content="<%= escMetaCanonicalUrl %>">
    <meta property="og:image" content="<%= escMetaOgImageUrl %>"><% if (metaOgImageUrl.startsWith("https://")) { %>
    <meta property="og:image:secure_url" content="<%= escMetaOgImageUrl %>"><% } %>
    <meta itemprop="name" content="<%= escMetaTitle %>">
    <meta itemprop="description" content="<%= escMetaDescription %>">
    <meta itemprop="image" content="<%= escMetaOgImageUrl %>">
    <link rel="image_src" href="<%= escMetaOgImageUrl %>">
    <meta property="og:image:type" content="image/png">
    <meta property="og:image:width" content="1200">
    <meta property="og:image:height" content="630">
    <meta property="og:image:alt" content="SE432 University Lab and Equipment Reservation System">
    <meta property="og:locale" content="en_US">

    <meta name="twitter:card" content="summary_large_image">
    <meta name="twitter:title" content="<%= escMetaTitle %>">
    <meta name="twitter:description" content="<%= escMetaDescription %>">
    <meta name="twitter:image" content="<%= escMetaOgImageUrl %>">
    <meta name="twitter:image:alt" content="SE432 University Lab and Equipment Reservation System">

    <link rel="icon" href="<%= escMetaCtx %>/favicon.ico?v=2" sizes="any">
    <link rel="icon" type="image/svg+xml" href="<%= escMetaCtx %>/favicon.svg?v=2">
    <link rel="icon" type="image/png" sizes="32x32" href="<%= escMetaCtx %>/images/favicon-32x32.png?v=2">
    <link rel="icon" type="image/png" sizes="16x16" href="<%= escMetaCtx %>/images/favicon-16x16.png?v=2">
    <link rel="apple-touch-icon" sizes="180x180" href="<%= escMetaCtx %>/images/apple-touch-icon.png?v=2">
    <link rel="manifest" href="<%= escMetaCtx %>/site.webmanifest?v=2">
