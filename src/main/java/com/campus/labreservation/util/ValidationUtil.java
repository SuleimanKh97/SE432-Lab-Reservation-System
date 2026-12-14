package com.campus.labreservation.util;

import com.campus.labreservation.model.MaintenanceSchedule;
import com.campus.labreservation.model.Resource;
import com.campus.labreservation.model.User;

import java.time.LocalTime;
import java.util.regex.Pattern;

/**
 * Input validation and XSS HTML-escaping helper methods.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern UNIVERSITY_ID_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{3,50}$");

    private ValidationUtil() {
    }

    public static boolean isNotBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static boolean isValidEmail(String email) {
        if (!isNotBlank(email)) {
            return false;
        }
        String trimmed = email.trim();
        return trimmed.length() <= 150 && EMAIL_PATTERN.matcher(trimmed).matches();
    }

    public static boolean isValidUniversityId(String universityId) {
        if (!isNotBlank(universityId)) {
            return false;
        }
        return UNIVERSITY_ID_PATTERN.matcher(universityId.trim()).matches();
    }

    public static boolean isValidTimeRange(LocalTime start, LocalTime end) {
        return start != null && end != null && end.isAfter(start);
    }

    public static boolean isValidRole(String role) {
        if (!isNotBlank(role)) {
            return false;
        }
        String r = role.trim().toUpperCase();
        return User.ROLE_STUDENT.equals(r)
                || User.ROLE_FACULTY.equals(r)
                || User.ROLE_LAB_ADMIN.equals(r)
                || User.ROLE_SYSTEM_ADMIN.equals(r);
    }

    public static boolean isValidSelfRegisterRole(String role) {
        if (!isNotBlank(role)) {
            return false;
        }
        String r = role.trim().toUpperCase();
        return User.ROLE_STUDENT.equals(r) || User.ROLE_FACULTY.equals(r);
    }

    public static boolean isValidResourceType(String resourceType) {
        if (!isNotBlank(resourceType)) {
            return false;
        }
        String t = resourceType.trim().toUpperCase();
        return Resource.TYPE_LABORATORY.equals(t)
                || Resource.TYPE_COMPUTER_WORKSTATION.equals(t)
                || Resource.TYPE_SCIENTIFIC_EQUIPMENT.equals(t)
                || Resource.TYPE_MEETING_ROOM.equals(t);
    }

    public static boolean isValidResourceStatus(String status) {
        if (!isNotBlank(status)) {
            return false;
        }
        String s = status.trim().toUpperCase();
        return Resource.STATUS_AVAILABLE.equals(s)
                || Resource.STATUS_UNAVAILABLE.equals(s)
                || Resource.STATUS_UNDER_MAINTENANCE.equals(s)
                || Resource.STATUS_INACTIVE.equals(s);
    }

    public static boolean isValidMaintenanceStatus(String status) {
        if (!isNotBlank(status)) {
            return false;
        }
        String s = status.trim().toUpperCase();
        return MaintenanceSchedule.STATUS_SCHEDULED.equals(s)
                || MaintenanceSchedule.STATUS_IN_PROGRESS.equals(s)
                || MaintenanceSchedule.STATUS_COMPLETED.equals(s)
                || MaintenanceSchedule.STATUS_CANCELLED.equals(s);
    }

    public static Integer parseIntOrNull(String value) {
        if (!isNotBlank(value)) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Escapes HTML special characters to mitigate XSS when rendering user input in JSP views.
     */
    public static String escapeHtml(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length() + 16);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&#x27;");
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString();
    }
}
