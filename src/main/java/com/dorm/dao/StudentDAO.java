package com.dorm.dao;

import com.dorm.model.Student;
import com.dorm.model.enums.Gender;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface StudentDAO extends GenericDAO<Student, String> {

    Optional<Student> findByAccountId(int accountId) throws SQLException;

    Optional<Student> findByEmail(String email) throws SQLException;

    boolean emailExists(String email) throws SQLException;

    List<Student> searchByName(String keyword) throws SQLException;

    List<Student> findByGender(Gender gender) throws SQLException;

    boolean studentIdExists(String studentId) throws SQLException;

    // Synced students who have not been issued a dorm account yet
    List<Student> findWithoutAccount() throws SQLException;

    // Students who do not hold any ACTIVE contract
    List<Student> findWithoutActiveContract() throws SQLException;

    // Students currently living in a room (ACTIVE contract)
    List<Student> findActiveResidentsByRoomId(int roomId) throws SQLException;
}
