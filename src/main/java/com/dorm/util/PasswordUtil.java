package com.dorm.util;

import com.dorm.exception.ServiceException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class PasswordUtil {

    public static String hash(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 6 || rawPassword.length() > 128) {
            throw new ServiceException("Password must contain 6 to 128 characters.");
        }
        if (rawPassword.matches(".*\\s.*")) {
            throw new ServiceException("Password must not contain whitespace.");
        }
        return sha256Hex(rawPassword);
    }

    public static boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) {
            return false;
        }
        return sha256Hex(rawPassword).equals(storedHash);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available.", e);
        }
    }
}
