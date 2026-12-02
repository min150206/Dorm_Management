package com.dorm.db;

import com.dorm.exception.ServiceException;
import com.dorm.util.PasswordUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseSetup {

    public static final String DEFAULT_ADMIN_USERNAME = "admin";
    public static final String DEFAULT_ADMIN_PASSWORD = "admin123";
    public static final String DEFAULT_STAFF_USERNAME = "staff";
    public static final String DEFAULT_STAFF_PASSWORD = "staff123";

    public static void initialize() {
        try (InputStream in = DatabaseSetup.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new ServiceException("schema.sql is missing.");
            }
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\uFEFF", "");
            Connection c = DatabaseConnection.getInstance().getConnection();
            try (Statement s = c.createStatement()) {
                s.execute(sql);
            }
            seedDefaultAccounts(c);
            seedDefaultRoomTypes(c);
            seedDefaultSyncedStudents(c);
        } catch (IOException | SQLException e) {
            throw new ServiceException("Failed to initialize the database: " + e.getMessage(), e);
        }
    }

    private static void seedDefaultAccounts(Connection c) throws SQLException {
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM account")) {
            if (rs.next() && rs.getLong(1) > 0) {
                return;
            }
        }
        String insert = "INSERT INTO account (username, password, role, is_active) VALUES (?, ?, ?, TRUE)";
        try (PreparedStatement ps = c.prepareStatement(insert)) {
            insertAccount(ps, DEFAULT_ADMIN_USERNAME, PasswordUtil.hash(DEFAULT_ADMIN_PASSWORD), "ADMIN");
            insertAccount(ps, DEFAULT_STAFF_USERNAME, PasswordUtil.hash(DEFAULT_STAFF_PASSWORD), "STAFF");
        }
    }

    private static void insertAccount(PreparedStatement ps, String username, String passwordHash, String role) throws SQLException {
        ps.setString(1, username);
        ps.setString(2, passwordHash);
        ps.setString(3, role);
        ps.executeUpdate();
    }

    private static void seedDefaultRoomTypes(Connection c) throws SQLException {
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM room_type")) {
            if (rs.next() && rs.getLong(1) > 0) {
                return;
            }
        }
        String insert = "INSERT INTO room_type (type_name, capacity, price) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(insert)) {
            insertRoomType(ps, "2-Bed Standard", 2, 1000000L);
            insertRoomType(ps, "4-Bed Standard", 4, 600000L);
            insertRoomType(ps, "6-Bed Economy", 6, 400000L);
        }
    }

    private static void insertRoomType(PreparedStatement ps, String name, int capacity, long price) throws SQLException {
        ps.setString(1, name);
        ps.setInt(2, capacity);
        ps.setLong(3, price);
        ps.executeUpdate();
    }

    // Pre-synced student profiles from the university system (account_id = NULL until issued)
    private static void seedDefaultSyncedStudents(Connection c) throws SQLException {
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM student")) {
            if (rs.next() && rs.getLong(1) > 0) {
                return;
            }
        }
        String insert = "INSERT INTO student (student_id, account_id, email, full_name, phone, gender) "
                      + "VALUES (?, NULL, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(insert)) {
            insertSyncedStudent(ps, "10422001", "10422001@student.vgu.edu.vn", "Nguyen Minh An", "0901234501", "MALE");
            insertSyncedStudent(ps, "10422002", "10422002@student.vgu.edu.vn", "Tran Gia Bao", "0901234502", "MALE");
            insertSyncedStudent(ps, "10422003", "10422003@student.vgu.edu.vn", "Le Thanh Ha", "0901234503", "FEMALE");
            insertSyncedStudent(ps, "10422004", "10422004@student.vgu.edu.vn", "Pham Mai Linh", "0901234504", "FEMALE");
        }
    }

    private static void insertSyncedStudent(PreparedStatement ps, String studentId, String email,
                                            String fullName, String phone, String gender) throws SQLException {
        ps.setString(1, studentId);
        ps.setString(2, email);
        ps.setString(3, fullName);
        ps.setString(4, phone);
        ps.setString(5, gender);
        ps.executeUpdate();
    }
}
