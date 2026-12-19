package com.skillbridge.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * PBKDF2 password hashing (PBKDF2WithHmacSHA256, random 16-byte salt per user).
 * Plain-text passwords are never stored - only the salt and the derived hash.
 */
public final class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 65_536;
    private static final int KEY_LENGTH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
        // utility class - no objects needed
    }

    public static String generateSalt() {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(String password, String base64Salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(),
                Base64.getDecoder().decode(base64Salt), ITERATIONS, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            return Base64.getEncoder().encodeToString(factory.generateSecret(spec).getEncoded());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 is not available on this JVM", e);
        } finally {
            spec.clearPassword(); // wipe the password characters from memory
        }
    }

    /** Constant-time comparison so the check does not leak timing information. */
    public static boolean verify(String password, String base64Salt, String expectedHash) {
        if (password == null || base64Salt == null || expectedHash == null) {
            return false;
        }
        byte[] actual = hash(password, base64Salt).getBytes();
        return MessageDigest.isEqual(actual, expectedHash.getBytes());
    }
}
