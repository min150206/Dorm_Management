package com.dorm.dao.impl;

import com.dorm.dao.RequestDAO;
import com.dorm.model.Request;
import com.dorm.model.enums.RequestStatus;
import com.dorm.model.enums.RequestType;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class RequestDAOImpl extends AbstractDAO<Request, Integer> implements RequestDAO {

    @Override
    protected String getTableName() {
        return "request";
    }

    @Override
    protected String getIdColumnName() {
        return "request_id";
    }

    @Override
    protected Request mapRow(ResultSet rs) throws SQLException {
        int resolvedByRaw = rs.getInt("resolved_by");
        Integer resolvedBy = rs.wasNull() ? null : resolvedByRaw;

        return new Request(
                rs.getInt("request_id"),
                rs.getString("student_id"),
                rs.getInt("room_id"),
                RequestType.fromString(rs.getString("request_type")),
                rs.getString("title"),
                rs.getString("description"),
                RequestStatus.fromString(rs.getString("request_status")),
                rs.getTimestamp("requested_time"),
                rs.getTimestamp("resolved_time"),
                resolvedBy
        );
    }

    @Override
    protected String getInsertSQL() {
        return "INSERT INTO request (student_id, room_id, request_type, title, description, "
             + "request_status, requested_time, resolved_time, resolved_by) "
             + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
    }

    @Override
    protected String getUpdateSQL() {
        return "UPDATE request SET student_id = ?, room_id = ?, request_type = ?, title = ?, description = ?, "
             + "request_status = ?, requested_time = ?, resolved_time = ?, resolved_by = ? "
             + "WHERE request_id = ?";
    }

    @Override
    protected void setInsertParameters(PreparedStatement ps, Request entity) throws SQLException {
        ps.setString(1, entity.getStudentId());
        ps.setInt(2, entity.getRoomId());
        ps.setString(3, entity.getRequestType().name());
        ps.setString(4, entity.getTitle());
        ps.setString(5, entity.getDescription());
        ps.setString(6, entity.getRequestStatus().name());
        ps.setTimestamp(7, entity.getRequestedTime() != null
                ? entity.getRequestedTime()
                : new Timestamp(System.currentTimeMillis()));
        ps.setTimestamp(8, entity.getResolvedTime());
        if (entity.getResolvedBy() != null) {
            ps.setInt(9, entity.getResolvedBy());
        } else {
            ps.setNull(9, Types.INTEGER);
        }
    }

    @Override
    protected void setUpdateParameters(PreparedStatement ps, Request entity) throws SQLException {
        ps.setString(1, entity.getStudentId());
        ps.setInt(2, entity.getRoomId());
        ps.setString(3, entity.getRequestType().name());
        ps.setString(4, entity.getTitle());
        ps.setString(5, entity.getDescription());
        ps.setString(6, entity.getRequestStatus().name());
        ps.setTimestamp(7, entity.getRequestedTime());
        ps.setTimestamp(8, entity.getResolvedTime());
        if (entity.getResolvedBy() != null) {
            ps.setInt(9, entity.getResolvedBy());
        } else {
            ps.setNull(9, Types.INTEGER);
        }
        ps.setInt(10, entity.getRequestId());
    }

    @Override
    public List<Request> findByStudentId(String studentId) throws SQLException {
        return queryList("SELECT * FROM request WHERE student_id = ? ORDER BY requested_time DESC", studentId);
    }

    @Override
    public List<Request> findByRoomId(int roomId) throws SQLException {
        return queryList("SELECT * FROM request WHERE room_id = ? ORDER BY requested_time DESC", roomId);
    }

    @Override
    public List<Request> findByType(RequestType type) throws SQLException {
        return queryList("SELECT * FROM request WHERE request_type = ? ORDER BY requested_time DESC", type.name());
    }

    @Override
    public List<Request> findByStatus(RequestStatus status) throws SQLException {
        return queryList("SELECT * FROM request WHERE request_status = ? ORDER BY requested_time DESC", status.name());
    }

    @Override
    public List<Request> findByResolvedBy(int accountId) throws SQLException {
        return queryList("SELECT * FROM request WHERE resolved_by = ? ORDER BY resolved_time DESC", accountId);
    }

    @Override
    public List<Request> findPendingRequests() throws SQLException {
        return queryList("SELECT * FROM request WHERE request_status = 'PENDING' ORDER BY requested_time ASC");
    }

    @Override
    public List<Integer> findRoomIdsWithOpenRequests() throws SQLException {
        String sql = "SELECT DISTINCT room_id FROM request WHERE request_status IN ('PENDING', 'PROCESSING')";
        List<Integer> ids = new ArrayList<>();
        try (Statement st = getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                ids.add(rs.getInt(1));
            }
        }
        return ids;
    }

    @Override
    public List<Integer> findRoomIdsWithOpenRequests(RequestType type) throws SQLException {
        String sql = "SELECT DISTINCT room_id FROM request "
                   + "WHERE request_status IN ('PENDING', 'PROCESSING') AND request_type = ?";
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }
}
