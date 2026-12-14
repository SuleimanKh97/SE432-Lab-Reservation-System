package com.campus.labreservation.util;

import javax.servlet.http.Part;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Validates and safely persists uploaded resource images (maximum 5MB, allowed image extensions,
 * content types, and binary magic-byte signatures).
 */
public final class ImageUploadUtil {

    public static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB

    private static final Set<String> ALLOWED_EXTENSIONS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(".jpg", ".jpeg", ".png", ".gif", ".webp"))
    );

    private static final Set<String> ALLOWED_CONTENT_TYPES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList("image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp"))
    );

    private ImageUploadUtil() {
    }

    /**
     * Validates an uploaded image's filename extension, content type, size (<= 5MB), and file header magic bytes.
     *
     * @param fileName    original filename
     * @param contentType MIME content type
     * @param bytes       raw file bytes
     * @return normalized lowercase extension (e.g. {@code ".png"})
     * @throws IllegalArgumentException if any validation check fails
     */
    public static String validateImageBytes(String fileName, String contentType, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("Uploaded image file is empty.");
        }
        if (bytes.length > MAX_IMAGE_SIZE_BYTES) {
            throw new IllegalArgumentException("Image size exceeds the maximum allowed limit of 5MB.");
        }
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("Uploaded image filename is missing.");
        }

        String sanitizedName = fileName.replace('\\', '/');
        int lastSlash = sanitizedName.lastIndexOf('/');
        if (lastSlash >= 0) {
            sanitizedName = sanitizedName.substring(lastSlash + 1);
        }
        int dotIndex = sanitizedName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == sanitizedName.length() - 1) {
            throw new IllegalArgumentException("Image file must have a valid extension (.jpg, .jpeg, .png, .gif, .webp).");
        }
        String ext = sanitizedName.substring(dotIndex).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Unsupported image file extension: " + ext
                    + ". Allowed: .jpg, .jpeg, .png, .gif, .webp.");
        }

        if (contentType != null && !contentType.trim().isEmpty()) {
            String normalizedCt = contentType.trim().toLowerCase();
            int semi = normalizedCt.indexOf(';');
            if (semi >= 0) {
                normalizedCt = normalizedCt.substring(0, semi).trim();
            }
            if (!ALLOWED_CONTENT_TYPES.contains(normalizedCt)) {
                throw new IllegalArgumentException("Unsupported image content type: " + contentType);
            }
        }

        if (!matchesMagicBytes(ext, bytes)) {
            throw new IllegalArgumentException("File content does not match a valid image signature for " + ext + ".");
        }

        return ext;
    }

    /**
     * Validates and saves a servlet multipart {@link Part} into {@code uploadDir} using a safe UUID filename.
     * Returns {@code null} if {@code part} is null or empty (no file uploaded).
     *
     * @param part      multipart file part
     * @param uploadDir destination directory
     * @return saved filename (UUID + extension), or {@code null} if no file was supplied
     * @throws IOException              if writing to disk fails
     * @throws IllegalArgumentException if validation fails (size > 5MB, invalid type/magic bytes)
     */
    public static String validateAndSave(Part part, Path uploadDir) throws IOException {
        if (part == null || part.getSize() == 0) {
            return null;
        }
        String submittedName = part.getSubmittedFileName();
        if (submittedName == null || submittedName.trim().isEmpty()) {
            return null;
        }
        if (part.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new IllegalArgumentException("Image size exceeds the maximum allowed limit of 5MB.");
        }

        byte[] bytes = readLimitedBytes(part.getInputStream(), MAX_IMAGE_SIZE_BYTES);
        String ext = validateImageBytes(submittedName, part.getContentType(), bytes);

        Files.createDirectories(uploadDir);
        String savedFileName = UUID.randomUUID().toString() + ext;
        Path target = uploadDir.resolve(savedFileName).normalize();
        if (!target.startsWith(uploadDir.normalize())) {
            throw new IllegalArgumentException("Invalid upload target path.");
        }
        Files.write(target, bytes);
        return savedFileName;
    }

    /**
     * Safely resolves an uploaded image filename within {@code uploadDir}, preventing path traversal.
     *
     * @return resolved normalized path, or {@code null} if the filename is invalid or escapes {@code uploadDir}
     */
    public static Path resolveSafeUploadPath(Path uploadDir, String fileName) {
        if (uploadDir == null || fileName == null || fileName.trim().isEmpty()) {
            return null;
        }
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            return null;
        }
        Path base = uploadDir.toAbsolutePath().normalize();
        Path resolved = base.resolve(fileName.trim()).normalize();
        if (!resolved.startsWith(base)) {
            return null;
        }
        return resolved;
    }

    private static byte[] readLimitedBytes(InputStream in, long maxBytes) throws IOException {
        try (InputStream stream = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = stream.read(buffer)) != -1) {
                total += read;
                if (total > maxBytes) {
                    throw new IllegalArgumentException("Image size exceeds the maximum allowed limit of 5MB.");
                }
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }

    private static boolean matchesMagicBytes(String ext, byte[] bytes) {
        if (".jpg".equals(ext) || ".jpeg".equals(ext)) {
            return bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF;
        }
        if (".png".equals(ext)) {
            return bytes.length >= 8
                    && (bytes[0] & 0xFF) == 0x89
                    && (bytes[1] & 0xFF) == 0x50
                    && (bytes[2] & 0xFF) == 0x4E
                    && (bytes[3] & 0xFF) == 0x47
                    && (bytes[4] & 0xFF) == 0x0D
                    && (bytes[5] & 0xFF) == 0x0A
                    && (bytes[6] & 0xFF) == 0x1A
                    && (bytes[7] & 0xFF) == 0x0A;
        }
        if (".gif".equals(ext)) {
            return bytes.length >= 6
                    && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8'
                    && (bytes[4] == '7' || bytes[4] == '9') && bytes[5] == 'a';
        }
        if (".webp".equals(ext)) {
            return bytes.length >= 12
                    && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
        }
        return false;
    }
}
