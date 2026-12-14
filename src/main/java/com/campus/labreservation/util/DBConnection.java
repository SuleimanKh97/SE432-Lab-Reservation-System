package com.campus.labreservation.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Central JDBC connection factory supporting MySQL defaults, environment/system property overrides,
 * and programmatic reconfiguration for isolated automated tests.
 */
public final class DBConnection {

    public static final String DEFAULT_DRIVER = "com.mysql.cj.jdbc.Driver";
    public static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/campus_lab_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    public static final String DEFAULT_PORT = "4000";
    public static final String DEFAULT_DB_NAME = "campus_lab_db";
    public static final String DEFAULT_SSL_MODE = "VERIFY_IDENTITY";
    public static final String DEFAULT_USER = "root";
    public static final String DEFAULT_PASSWORD = "";

    private static volatile String configuredDriver;
    private static volatile String configuredUrl;
    private static volatile String configuredUser;
    private static volatile String configuredPassword;
    private static volatile boolean explicitlyConfigured = false;

    private DBConnection() {
    }

    /**
     * Programmatically overrides JDBC connection settings (primarily for unit/integration tests).
     */
    public static synchronized void configure(String driver, String url, String user, String password) {
        configuredDriver = driver;
        configuredUrl = url;
        configuredUser = user;
        configuredPassword = password != null ? password : "";
        explicitlyConfigured = true;
    }

    /**
     * Clears programmatic overrides and reverts to system properties / environment variables / defaults.
     */
    public static synchronized void resetDefaults() {
        configuredDriver = null;
        configuredUrl = null;
        configuredUser = null;
        configuredPassword = null;
        explicitlyConfigured = false;
    }

    public static String getDriver() {
        if (explicitlyConfigured) {
            return configuredDriver;
        }
        return resolveSetting("DB_DRIVER", DEFAULT_DRIVER);
    }

    public static String getUrl() {
        if (explicitlyConfigured) {
            return configuredUrl;
        }
        return resolveJdbcUrl();
    }

    /**
     * Resolves the JDBC URL from system properties or environment variables:
     * <ol>
     *   <li>If {@code DB_URL} is set and non-blank, returns it directly.</li>
     *   <li>Otherwise, if {@code DB_HOST} is set and non-blank, assembles a MySQL/TiDB Cloud JDBC URL
     *       using {@code DB_PORT} (default {@code 4000}), {@code DB_NAME} (default {@code campus_lab_db}),
     *       and {@code DB_SSL_MODE} (default {@code VERIFY_IDENTITY}). When {@code DB_SSL_MODE} is
     *       {@code DISABLED} (case-insensitive), {@code enabledTLSProtocols} is omitted and
     *       {@code allowPublicKeyRetrieval=true} is appended.</li>
     *   <li>Otherwise, falls back to {@link #DEFAULT_URL}.</li>
     * </ol>
     */
    public static String resolveJdbcUrl() {
        String explicitUrl = resolveTrimmedSetting("DB_URL", null);
        if (explicitUrl != null) {
            return explicitUrl;
        }

        String host = resolveTrimmedSetting("DB_HOST", null);
        if (host != null) {
            String port = resolveTrimmedSetting("DB_PORT", DEFAULT_PORT);
            String dbName = resolveTrimmedSetting("DB_NAME", DEFAULT_DB_NAME);
            String sslMode = resolveTrimmedSetting("DB_SSL_MODE", DEFAULT_SSL_MODE);

            StringBuilder url = new StringBuilder();
            url.append("jdbc:mysql://")
                    .append(host)
                    .append(':')
                    .append(port)
                    .append('/')
                    .append(dbName)
                    .append("?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC&sslMode=")
                    .append(sslMode);
            if ("DISABLED".equalsIgnoreCase(sslMode)) {
                url.append("&allowPublicKeyRetrieval=true");
            } else {
                url.append("&enabledTLSProtocols=TLSv1.2,TLSv1.3");
            }
            return url.toString();
        }

        return DEFAULT_URL;
    }

    public static String getUser() {
        if (explicitlyConfigured) {
            return configuredUser;
        }
        return resolveTrimmedSetting("DB_USER", DEFAULT_USER);
    }

    public static String getPassword() {
        if (explicitlyConfigured) {
            return configuredPassword;
        }
        return resolveSetting("DB_PASSWORD", DEFAULT_PASSWORD);
    }

    /**
     * Opens and returns a new JDBC {@link Connection}.
     *
     * @return open database connection
     * @throws SQLException if the driver cannot be loaded or the connection fails
     */
    public static Connection getConnection() throws SQLException {
        String driver = getDriver();
        if (driver != null && !driver.trim().isEmpty()) {
            try {
                Class.forName(driver.trim());
            } catch (ClassNotFoundException e) {
                throw new SQLException("JDBC Driver class not found: " + driver, e);
            }
        }
        String url = getUrl();
        String user = getUser();
        try {
            return DriverManager.getConnection(url, user, getPassword());
        } catch (SQLException e) {
            System.err.println("[DBConnection] Connection failed to " + url + " as user '" + user
                    + "' (SQLState=" + e.getSQLState() + ", ErrorCode=" + e.getErrorCode() + "): " + e.getMessage());
            throw e;
        }
    }

    private static String resolveSetting(String key, String defaultValue) {
        String prop = System.getProperty(key);
        if (prop != null && !prop.isEmpty()) {
            return prop;
        }
        String env = System.getenv(key);
        if (env != null && !env.isEmpty()) {
            return env;
        }
        return defaultValue;
    }

    private static String resolveTrimmedSetting(String key, String defaultValue) {
        String prop = System.getProperty(key);
        if (prop != null && !prop.trim().isEmpty()) {
            return prop.trim();
        }
        String env = System.getenv(key);
        if (env != null && !env.trim().isEmpty()) {
            return env.trim();
        }
        return defaultValue;
    }
}
