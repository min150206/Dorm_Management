package com.dorm.util;

import com.dorm.dao.ContractDAO;
import com.dorm.dao.StudentDAO;
import com.dorm.exception.ServiceException;
import com.dorm.model.enums.Role;

import java.sql.SQLException;
import java.util.Locale;

public class ValidationUtils {

    public static String requireText(String value, String fieldName, int maxLength) {
        if (value == null || value.trim().isEmpty() || value.trim().length() > maxLength) {
            throw new ServiceException(fieldName + " is required (max " + maxLength + " characters).");
        }
        return value.trim();
    }

    public static String requireUsername(String value) {
        String normalized = requireText(value, "Username", 20).toLowerCase(Locale.ROOT);
        if (!normalized.matches("^[a-z0-9_]+$")) {
            throw new ServiceException("Username may only contain lowercase letters, digits, and underscores.");
        }
        return normalized;
    }

    public static String requireStudentId(String value) {
        String normalized = requireText(value, "Student ID", 10);
        if (!normalized.matches("^[0-9]+$")) {
            throw new ServiceException("Student ID must contain digits only.");
        }
        return normalized;
    }

    public static String requireEmail(String value) {
        String normalized = requireText(value, "Email", 255).toLowerCase(Locale.ROOT);
        if (!normalized.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new ServiceException("Invalid email format.");
        }
        return normalized;
    }

    public static String requirePhone(String value) {
        if (value == null || !value.trim().matches("^0[0-9]{9}$")) {
            throw new ServiceException("Phone number must contain exactly 10 digits starting with 0.");
        }
        return value.trim();
    }

    public static String currentStudentId(StudentDAO studentDao) {
        Session.requireLogin();
        try {
            return studentDao.findByAccountId(Session.getAccount().getId())
                    .orElseThrow(() -> new ServiceException("Student profile not found."))
                    .getId();
        } catch (SQLException e) {
            throw new ServiceException("Error checking student profile: " + e.getMessage(), e);
        }
    }

    public static void checkStudentOwnership(String studentId, StudentDAO studentDao) {
        Session.requireLogin();
        if (Session.getAccount().getRole() == Role.STUDENT
                && !currentStudentId(studentDao).equals(studentId)) {
            throw new ServiceException("Access denied: You can only view your own records.");
        }
    }

    public static void checkRoomAccess(int roomId, StudentDAO studentDao, ContractDAO contractDao) {
        Session.requireLogin();
        if (Session.getAccount().getRole() != Role.STUDENT) {
            return;
        }
        try {
            boolean livesHere = contractDao.findActiveByStudentId(currentStudentId(studentDao)).stream()
                    .anyMatch(c -> c.getRoomId() == roomId);
            if (!livesHere) {
                throw new ServiceException("Access denied: You do not live in this room.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Error checking room access: " + e.getMessage(), e);
        }
    }
}
