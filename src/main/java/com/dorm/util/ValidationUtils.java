package com.dorm.util;

import com.dorm.dao.ContractDAO;
import com.dorm.dao.StudentDAO;
import com.dorm.exception.ServiceException;
import com.dorm.model.enums.Role;
import java.sql.SQLException;

public class ValidationUtils {

    public static String requireText(String value, String fieldName, int maxLength) {
        if (value == null || value.trim().isEmpty() || value.trim().length() > maxLength) {
            throw new ServiceException(fieldName + " is required (max " + maxLength + " characters).");
        }
        return value.trim();
    }

    public static void requirePhone(String value) {
        if (value == null || !value.matches("0[0-9]{9}")) {
            throw new ServiceException("Phone number must contain exactly 10 digits starting with 0.");
        }
    }

    // Returns the student ID linked to the logged-in student account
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

    // Students may only touch their own records; staff and admin are not restricted
    public static void checkStudentOwnership(String studentId, StudentDAO studentDao) {
        Session.requireLogin();
        if (Session.getAccount().getRole() == Role.STUDENT
                && !currentStudentId(studentDao).equals(studentId)) {
            throw new ServiceException("Access denied: You can only view your own records.");
        }
    }

    // Students may only see a room they currently live in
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
