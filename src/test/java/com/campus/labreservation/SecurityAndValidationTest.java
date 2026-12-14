package com.campus.labreservation;

import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.User;
import com.campus.labreservation.util.ImageUploadUtil;
import com.campus.labreservation.util.PasswordUtil;
import com.campus.labreservation.util.ValidationUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.servlet.http.Part;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies PBKDF2 password hashing, seed credential hashes, input validation,
 * XSS HTML escaping, and image upload security (5MB cap, extension/content-type/magic-byte checks,
 * path traversal protection).
 */
class SecurityAndValidationTest {

    @Test
    void passwordHashingUsesUniqueSaltsAndVerifiesCorrectly() {
        String hash1 = PasswordUtil.hashPassword("SecurePass!2026");
        String hash2 = PasswordUtil.hashPassword("SecurePass!2026");

        assertNotNull(hash1);
        assertTrue(hash1.startsWith("pbkdf2:65536:"));
        assertNotEquals(hash1, hash2, "Random salts must produce distinct hashes");
        assertTrue(PasswordUtil.verifyPassword("SecurePass!2026", hash1));
        assertTrue(PasswordUtil.verifyPassword("SecurePass!2026", hash2));
        assertFalse(PasswordUtil.verifyPassword("WrongPassword", hash1));
        assertFalse(PasswordUtil.verifyPassword("", hash1));
        assertFalse(PasswordUtil.verifyPassword(null, hash1));
        assertFalse(PasswordUtil.verifyPassword("SecurePass!2026", "invalid:format"));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(""));
    }

    @Test
    void seededDemoAccountHashesMatchPassword123Bang() {
        String[] seededHashes = {
                "pbkdf2:65536:zalOk6pgRz+FptePH+bkwQ==:JFdRb88KKkao/QJaOInRfukeWnE666pnW5e8fP2Antk=",
                "pbkdf2:65536:P6t+aci40Ee5j61yt2BA1Q==:UiqpXQ/q1lmnNOCLYbFWyRpnXrWa15Mqzvv4p7D5mVE=",
                "pbkdf2:65536:CCErVgM8CrxV+U64NqusoA==:POj584DJ2Za7MJDMmbnjTYysn60ILRJEwF+XJujTl0Q=",
                "pbkdf2:65536:TLZWnmiB7uC2khfdWtI6tg==:/5xlZn0gVVSfGVeORDRK/yn17W2vNuhfdYbQFTaElRc="
        };
        for (String h : seededHashes) {
            assertTrue(PasswordUtil.verifyPassword("Password123!", h),
                    "Seeded hash must verify against Password123!");
        }
    }

    @Test
    void validationUtilChecksEmailsUniversityIdsRolesTimesAndEscapesHtml() {
        assertTrue(ValidationUtil.isValidEmail("student@uni.edu"));
        assertFalse(ValidationUtil.isValidEmail("not-an-email"));
        assertFalse(ValidationUtil.isValidEmail("   "));

        assertTrue(ValidationUtil.isValidUniversityId("STU-2026-001"));
        assertFalse(ValidationUtil.isValidUniversityId("AB"));
        assertFalse(ValidationUtil.isValidUniversityId("bad id with spaces"));

        assertTrue(ValidationUtil.isValidTimeRange(LocalTime.of(9, 0), LocalTime.of(11, 0)));
        assertFalse(ValidationUtil.isValidTimeRange(LocalTime.of(11, 0), LocalTime.of(11, 0)));
        assertFalse(ValidationUtil.isValidTimeRange(LocalTime.of(12, 0), LocalTime.of(10, 0)));

        assertTrue(ValidationUtil.isValidSelfRegisterRole(User.ROLE_STUDENT));
        assertTrue(ValidationUtil.isValidSelfRegisterRole(User.ROLE_FACULTY));
        assertFalse(ValidationUtil.isValidSelfRegisterRole(User.ROLE_LAB_ADMIN));
        assertFalse(ValidationUtil.isValidSelfRegisterRole(User.ROLE_SYSTEM_ADMIN));
        assertTrue(ValidationUtil.isValidRole(User.ROLE_SYSTEM_ADMIN));

        assertTrue(ValidationUtil.isValidResourceType(Resource.TYPE_LABORATORY));
        assertTrue(ValidationUtil.isValidResourceStatus(Resource.STATUS_UNDER_MAINTENANCE));
        assertFalse(ValidationUtil.isValidResourceStatus("UNKNOWN_STATUS"));

        String escaped = ValidationUtil.escapeHtml("<script>alert('xss' & \"1\")</script>");
        assertEquals("&lt;script&gt;alert(&#x27;xss&#x27; &amp; &quot;1&quot;)&lt;/script&gt;", escaped);
    }

    @Test
    void imageUploadRejectsOversizedFilesOver5MB() {
        byte[] oversized = new byte[(int) ImageUploadUtil.MAX_IMAGE_SIZE_BYTES + 1];
        // Valid PNG signature at start
        oversized[0] = (byte) 0x89;
        oversized[1] = 0x50;
        oversized[2] = 0x4E;
        oversized[3] = 0x47;
        oversized[4] = 0x0D;
        oversized[5] = 0x0A;
        oversized[6] = 0x1A;
        oversized[7] = 0x0A;

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ImageUploadUtil.validateImageBytes("large.png", "image/png", oversized));
        assertTrue(ex.getMessage().contains("5MB"));
    }

    @Test
    void imageUploadRejectsInvalidExtensionContentTypeAndSpoofedMagicBytes() {
        byte[] validPng = new byte[]{
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x01
        };
        assertEquals(".png", ImageUploadUtil.validateImageBytes("photo.PNG", "image/png", validPng));

        // Disallowed extension (.jsp / .exe)
        assertThrows(IllegalArgumentException.class,
                () -> ImageUploadUtil.validateImageBytes("shell.jsp", "image/png", validPng));

        // Disallowed content type
        assertThrows(IllegalArgumentException.class,
                () -> ImageUploadUtil.validateImageBytes("photo.png", "text/html", validPng));

        // Spoofed magic bytes (HTML script renamed to .png)
        byte[] spoofed = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class,
                () -> ImageUploadUtil.validateImageBytes("fake.png", "image/png", spoofed));
    }

    @Test
    void imageUploadSavesValidPartWithUuidAndPreventsPathTraversal(@TempDir Path tempDir) throws IOException {
        byte[] validJpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
        Part mockPart = createMockPart("../../evil.jpg", "image/jpeg", validJpeg);

        String savedName = ImageUploadUtil.validateAndSave(mockPart, tempDir);
        assertNotNull(savedName);
        assertTrue(savedName.endsWith(".jpg"));
        assertFalse(savedName.contains(".."));
        assertTrue(Files.exists(tempDir.resolve(savedName)));

        // Path traversal rejection in resolveSafeUploadPath
        assertNull(ImageUploadUtil.resolveSafeUploadPath(tempDir, "../secret.txt"));
        assertNull(ImageUploadUtil.resolveSafeUploadPath(tempDir, "sub/file.jpg"));
        assertNull(ImageUploadUtil.resolveSafeUploadPath(tempDir, "sub\\file.jpg"));
        assertEquals(tempDir.toAbsolutePath().normalize().resolve(savedName),
                ImageUploadUtil.resolveSafeUploadPath(tempDir, savedName));
    }

    private static Part createMockPart(final String submittedFileName, final String contentType, final byte[] bytes) {
        return (Part) Proxy.newProxyInstance(
                Part.class.getClassLoader(),
                new Class<?>[]{Part.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getSubmittedFileName":
                            return submittedFileName;
                        case "getContentType":
                            return contentType;
                        case "getSize":
                            return (long) bytes.length;
                        case "getInputStream":
                            return new ByteArrayInputStream(bytes);
                        default:
                            return null;
                    }
                }
        );
    }
}
