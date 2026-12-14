package com.campus.labreservation;

import com.campus.labreservation.util.DBConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies JDBC URL resolution in {@link DBConnection} across local defaults,
 * explicit {@code DB_URL} overrides, and TiDB Cloud / Render {@code DB_HOST} assembly.
 */
class DBConnectionConfigTest {

    private static final String[] MANAGED_PROPERTIES = {
            "DB_URL",
            "DB_HOST",
            "DB_PORT",
            "DB_NAME",
            "DB_SSL_MODE"
    };

    private final Map<String, String> originalProperties = new HashMap<>();

    @BeforeEach
    void setUp() {
        DBConnection.resetDefaults();
        originalProperties.clear();
        for (String key : MANAGED_PROPERTIES) {
            originalProperties.put(key, System.getProperty(key));
            System.clearProperty(key);
        }
    }

    @AfterEach
    void tearDown() {
        DBConnection.resetDefaults();
        for (Map.Entry<String, String> entry : originalProperties.entrySet()) {
            if (entry.getValue() == null) {
                System.clearProperty(entry.getKey());
            } else {
                System.setProperty(entry.getKey(), entry.getValue());
            }
        }
    }

    @Test
    void fallsBackToDefaultLocalhostUrlWhenNeitherDbUrlNorDbHostIsSet() {
        assertEquals(DBConnection.DEFAULT_URL, DBConnection.resolveJdbcUrl());
        assertEquals(DBConnection.DEFAULT_URL, DBConnection.getUrl());
    }

    @Test
    void explicitDbUrlTakesPrecedenceOverDbHost() {
        String customUrl = "jdbc:mysql://custom-host:3307/custom_db?serverTimezone=UTC";
        System.setProperty("DB_URL", customUrl);
        System.setProperty("DB_HOST", "gateway01.eu-central-1.prod.aws.tidbcloud.com");
        System.setProperty("DB_PORT", "4000");
        System.setProperty("DB_NAME", "ignored_db");

        assertEquals(customUrl, DBConnection.resolveJdbcUrl());
        assertEquals(customUrl, DBConnection.getUrl());
    }

    @Test
    void dbHostUsesTiDbDefaultsForPortNameAndVerifyIdentitySslMode() {
        System.setProperty("DB_HOST", "gateway01.eu-central-1.prod.aws.tidbcloud.com");

        String expected = "jdbc:mysql://gateway01.eu-central-1.prod.aws.tidbcloud.com:4000/campus_lab_db"
                + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC"
                + "&sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3";

        assertEquals(expected, DBConnection.resolveJdbcUrl());
        assertEquals(expected, DBConnection.getUrl());
    }

    @Test
    void dbHostWithCustomPortNameAndDisabledSslOmitsTlsProtocolsAndEnablesPublicKeyRetrieval() {
        System.setProperty("DB_HOST", "mysql.internal");
        System.setProperty("DB_PORT", "3306");
        System.setProperty("DB_NAME", "campus_lab_staging");
        System.setProperty("DB_SSL_MODE", "DISABLED");

        String resolved = DBConnection.resolveJdbcUrl();
        String expected = "jdbc:mysql://mysql.internal:3306/campus_lab_staging"
                + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC"
                + "&sslMode=DISABLED&allowPublicKeyRetrieval=true";

        assertEquals(expected, resolved);
        assertFalse(resolved.contains("enabledTLSProtocols"));
        assertTrue(resolved.contains("allowPublicKeyRetrieval=true"));
    }

    @Test
    void blankDbUrlFallsThroughToDbHostAndCaseInsensitiveDisabledSslMode() {
        System.setProperty("DB_URL", "   ");
        System.setProperty("DB_HOST", "db.local");
        System.setProperty("DB_SSL_MODE", "disabled");

        String expected = "jdbc:mysql://db.local:4000/campus_lab_db"
                + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC"
                + "&sslMode=disabled&allowPublicKeyRetrieval=true";

        assertEquals(expected, DBConnection.resolveJdbcUrl());
    }
}
