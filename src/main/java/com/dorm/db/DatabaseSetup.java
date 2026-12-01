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

    //Admin account, created when the account table is empty
    public static final String DEFAULT_ADMIN_EMAIL = "admin@dorm.com";
    public static final String DEFAULT_ADMIN_PASSWORD = "admin123";

    // Called once when the app starts: creates missing tables, then seeds the first admin
    public static void initialize() {
        try (InputStream in = DatabaseSetup.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new ServiceException("schema.sql is missing.");
            }
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Connection c = DatabaseConnection.getInstance().getConnection();
            try (Statement s = c.createStatement()) {
                s.execute(sql);
            }
            seedDefaultAdmin(c);
            seedDefaultRoomTypes(c);
        } catch (IOException | SQLException e) {
            throw new ServiceException("Failed to initialize the database: " + e.getMessage(), e);
        }
    }

    private static void seedDefaultAdmin(Connection c) throws SQLException {
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM account")) {
            if (rs.next() && rs.getLong(1) > 0) {
                return;
            }
        }
        String insert = "INSERT INTO account (email, password, role) VALUES (?, ?, 'ADMIN')";
        try (PreparedStatement ps = c.prepareStatement(insert)) {
            ps.setString(1, DEFAULT_ADMIN_EMAIL);
            ps.setString(2, PasswordUtil.validate(DEFAULT_ADMIN_PASSWORD));
            ps.executeUpdate();
        }
    }

    // Seeds basic room types on an empty database so rooms can be added right away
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
}
