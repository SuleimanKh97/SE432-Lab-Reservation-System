package com.campus.labreservation.controller;

import com.campus.labreservation.util.ImageUploadUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Safely serves uploaded resource image files from the configured upload directory,
 * strictly preventing path traversal.
 */
@WebServlet("/uploads/*")
public class UploadedImageServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.length() <= 1) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // Strip leading slash; ImageUploadUtil.resolveSafeUploadPath rejects any remaining /, \, or ..
        String fileName = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        Path uploadDir = ControllerHelper.resolveUploadDir(getServletContext());
        Path safePath = ImageUploadUtil.resolveSafeUploadPath(uploadDir, fileName);

        if (safePath == null || !Files.exists(safePath) || !Files.isRegularFile(safePath)) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String contentType = resolveImageContentType(fileName);
        if (contentType == null) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        resp.setContentType(contentType);
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Cache-Control", "public, max-age=86400");
        resp.setContentLengthLong(Files.size(safePath));

        try (OutputStream out = resp.getOutputStream()) {
            Files.copy(safePath, out);
        }
    }

    private String resolveImageContentType(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        return null;
    }
}
