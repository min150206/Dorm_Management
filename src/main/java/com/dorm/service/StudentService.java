package com.dorm.service;

import com.dorm.model.Student;
import com.dorm.model.enums.Gender;
import java.util.List;
import java.util.Optional;

public interface StudentService {

    Optional<Student> getStudentById(String studentId);

    List<Student> getAllStudents();

    List<Student> searchStudentsByName(String keyword);

    List<Student> getStudentsByGender(Gender gender);

    // Synced students who have not yet been issued a dorm account
    List<Student> getStudentsWithoutAccount();

    // Students without an ACTIVE contract
    List<Student> getStudentsWithoutRoom();

    // Active residents currently living in a room
    List<Student> getResidentsOfRoom(int roomId);
}
