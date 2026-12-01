package com.dorm.util;

import com.dorm.exception.ServiceException;

// Simple password validation and comparison helper
public class PasswordUtil {

    public static String validate(String password) {
        if (password == null || password.length() < 6 || password.length() > 128) {
            throw new ServiceException("Password must contain 6 to 128 characters.");
        }
        return password;
    }

    public static boolean matches(String rawPassword, String storedPassword) {
        if (rawPassword == null || storedPassword == null) {
            return false;
        }
        return rawPassword.equals(storedPassword);
    }
}
