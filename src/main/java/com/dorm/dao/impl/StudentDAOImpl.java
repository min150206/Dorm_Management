package com.dorm.dao.impl;

import com.dorm.dao.StudentDAO;
import com.dorm.model.Student;
import com.dorm.model.enums.Gender;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Optional;

public class StudentDAOImpl extends AbstractDAO<Student, String> implements StudentDAO {

    @Override
    protected String getTableName() {
        return "student";
    }

    @Override
    protected String getIdColumnName() {
        return "student_id";
    }

    @Override
    protected Student mapRow(ResultSet rs) throws SQLException {
        int accountIdRaw = rs.getInt("account_id");
        Integer accountId = rs.wasNull() ? null : accountIdRaw;
        String genderStr = rs.getString("gender");
        return new Student(
                rs.getString("student_id"),
                accountId,
                rs.getString("email"),
                rs.getString("full_name"),
                rs.getString("phone"),
                genderStr != null ? Gender.fromString(genderStr) : null
        );
    }

    @Override
    protected String getInsertSQL() {
        return "INSERT INTO student (student_id, account_id, email, full_name, phone, gender) "
             + "VALUES (?, ?, ?, ?, ?, ?)";
    }

    @Override
    protected String getUpdateSQL() {
        return "UPDATE student SET account_id = ?, email = ?, full_name = ?, phone = ?, gender = ? "
             + "WHERE student_id = ?";
    }

    @Override
    protected void setInsertParameters(PreparedStatement ps, Student entity) throws SQLException {
        ps.setString(1, entity.getStudentId());
        if (entity.getAccountId() != null) {
            ps.setInt(2, entity.getAccountId());
        } else {
            ps.setNull(2, Types.INTEGER);
        }
        ps.setString(3, entity.getEmail());
        ps.setString(4, entity.getFullName());
        ps.setString(5, entity.getPhone());
        ps.setString(6, entity.getGender() != null ? entity.getGender().name() : null);
    }

    @Override
    protected void setUpdateParameters(PreparedStatement ps, Student entity) throws SQLException {
        if (entity.getAccountId() != null) {
            ps.setInt(1, entity.getAccountId());
        } else {
            ps.setNull(1, Types.INTEGER);
        }
        ps.setString(2, entity.getEmail());
        ps.setString(3, entity.getFullName());
        ps.setString(4, entity.getPhone());
        ps.setString(5, entity.getGender() != null ? entity.getGender().name() : null);
        ps.setString(6, entity.getStudentId());
    }

    // student_id is a manual VARCHAR primary key, no auto-generated keys to fetch
    @Override
    public Student save(Student entity) throws SQLException {
        String sql = getInsertSQL();
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            setInsertParameters(ps, entity);
            ps.executeUpdate();
        }
        return entity;
    }

    @Override
    public Optional<Student> findByAccountId(int accountId) throws SQLException {
        return querySingle("SELECT * FROM student WHERE account_id = ?", accountId);
    }

    @Override
    public Optional<Student> findByEmail(String email) throws SQLException {
        return querySingle("SELECT * FROM student WHERE email = ?", email);
    }

    @Override
    public boolean emailExists(String email) throws SQLException {
        return findByEmail(email).isPresent();
    }

    @Override
    public List<Student> searchByName(String keyword) throws SQLException {
        String pattern = "%" + keyword.toLowerCase() + "%";
        return queryList("SELECT * FROM student WHERE LOWER(full_name) LIKE ? ORDER BY student_id", pattern);
    }

    @Override
    public List<Student> findByGender(Gender gender) throws SQLException {
        return queryList("SELECT * FROM student WHERE gender = ? ORDER BY student_id", gender.name());
    }

    @Override
    public boolean studentIdExists(String studentId) throws SQLException {
        return existsById(studentId);
    }

    @Override
    public List<Student> findWithoutAccount() throws SQLException {
        return queryList("SELECT * FROM student WHERE account_id IS NULL ORDER BY student_id");
    }

    @Override
    public List<Student> findWithoutActiveContract() throws SQLException {
        return queryList(
            "SELECT s.* FROM student s WHERE NOT EXISTS ("
          + "SELECT 1 FROM contract c WHERE c.student_id = s.student_id AND c.contract_status = 'ACTIVE') "
          + "ORDER BY s.student_id"
        );
    }

    @Override
    public List<Student> findActiveResidentsByRoomId(int roomId) throws SQLException {
        return queryList(
            "SELECT s.* FROM student s JOIN contract c ON c.student_id = s.student_id "
          + "WHERE c.room_id = ? AND c.contract_status = 'ACTIVE' ORDER BY s.full_name",
            roomId
        );
    }
}
