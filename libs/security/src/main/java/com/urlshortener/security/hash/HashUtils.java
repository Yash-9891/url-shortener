package com.urlshortener.security.hash;

import org.apache.commons.codec.digest.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Utility class for secure hashing operations.
 */
public final class HashUtils {
    
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int SALT_LENGTH = 16;
    
    private HashUtils() {}
    
    /**
     * Hash an IP address for privacy-compliant storage.
     * Uses SHA-256 with a rotating daily salt.
     */
    public static String hashIp(String ip, String salt) {
        return DigestUtils.sha256Hex(ip + salt);
    }
    
    /**
     * Hash a password with bcrypt-style salting.
     * For API keys, tokens, etc.
     */
    public static String hashWithSalt(String value) {
        byte[] salt = new byte[SALT_LENGTH];
        SECURE_RANDOM.nextBytes(salt);
        String saltHex = bytesToHex(salt);
        String hash = DigestUtils.sha256Hex(saltHex + value);
        return saltHex + ":" + hash;
    }
    
    /**
     * Verify a value against a salted hash.
     */
    public static boolean verifyHash(String value, String saltedHash) {
        String[] parts = saltedHash.split(":");
        if (parts.length != 2) return false;
        String salt = parts[0];
        String expectedHash = parts[1];
        String actualHash = DigestUtils.sha256Hex(salt + value);
        return MessageDigest.isEqual(
            expectedHash.getBytes(StandardCharsets.UTF_8),
            actualHash.getBytes(StandardCharsets.UTF_8)
        );
    }
    
    /**
     * Generate a secure random API key.
     */
    public static String generateApiKey() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return "sk_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    
    /**
     * Get the prefix of an API key for display.
     */
    public static String getApiKeyPrefix(String apiKey) {
        if (apiKey == null || apiKey.length() < 12) {
            return apiKey;
        }
        return apiKey.substring(0, 8) + "...";
    }
    
    /**
     * Generate a secure random token.
     */
    public static String generateSecureToken(int byteLength) {
        byte[] bytes = new byte[byteLength];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    
    /**
     * Create a fingerprint from request attributes.
     */
    public static String createFingerprint(String ip, String userAgent, String acceptLanguage) {
        String combined = String.join("|", 
            ip != null ? ip : "",
            userAgent != null ? userAgent : "",
            acceptLanguage != null ? acceptLanguage : ""
        );
        return DigestUtils.sha256Hex(combined).substring(0, 16);
    }
    
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
