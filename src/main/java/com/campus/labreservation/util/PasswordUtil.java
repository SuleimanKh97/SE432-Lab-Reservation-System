package com.campus.labreservation.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * Password hashing and verification using PBKDF2WithHmacSHA256 with random 16-byte salt.
 * Stored format: {@code pbkdf2:65536:<base64Salt>:<base64Hash>}.
 */
public final class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2";
    private static final int ITERATIONS = 65536;
    private static final int SALT_BYTES = 16;
    private static final int KEY_LENGTH_BITS = 256;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    /**
     * Generates a salted PBKDF2WithHmacSHA256 hash for the given plaintext password.
     *
     * @param plain plaintext password (must not be null or empty)
     * @return encoded hash string {@code pbkdf2:65536:<base64Salt>:<base64Hash>}
     */
    public static String hashPassword(String plain) {
        if (plain == null || plain.isEmpty()) {
            throw new IllegalArgumentException("Password must not be null or empty.");
        }
        byte[] salt = new byte[SALT_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        byte[] hash = deriveKey(plain.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS);
        return PREFIX + ":" + ITERATIONS + ":"
                + Base64.getEncoder().encodeToString(salt) + ":"
                + Base64.getEncoder().encodeToString(hash);
    }

    /**
     * Verifies a plaintext password against a stored PBKDF2 hash using constant-time comparison.
     *
     * @param plain  candidate plaintext password
     * @param stored stored hash string
     * @return {@code true} if the password matches; {@code false} otherwise
     */
    public static boolean verifyPassword(String plain, String stored) {
        if (plain == null || plain.isEmpty() || stored == null || stored.trim().isEmpty()) {
            return false;
        }
        String[] parts = stored.trim().split(":");
        if (parts.length != 4 || !PREFIX.equals(parts[0])) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            if (iterations <= 0) {
                return false;
            }
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expectedHash = Base64.getDecoder().decode(parts[3]);
            byte[] actualHash = deriveKey(plain.toCharArray(), salt, iterations, expectedHash.length * 8);
            return MessageDigest.isEqual(expectedHash, actualHash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] deriveKey(char[] password, byte[] salt, int iterations, int keyLengthBits) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyLengthBits);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance(ALGORITHM);
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Unable to derive PBKDF2 password hash.", e);
        } finally {
            spec.clearPassword();
        }
    }
}
