package com.dorm.service;

import com.dorm.model.Account;
import com.dorm.model.Student;
import java.util.List;
import java.util.Optional;

public interface AuthService {

    Optional<Account> login(String username, String password);

    List<Account> getAllAccounts();

    // Issues a dorm account (username = studentId) for an already-synced student profile
    Account issueStudentAccount(String studentId, String password);

    // Creates or links a student profile and dorm login account
    Account registerStudent(String email, String password,
                            String studentId, String fullName,
                            String phone, String gender);

    Account registerAdmin(String username, String password);

    Account registerStaff(String username, String password);

    boolean setAccountActive(int accountId, boolean active);

    boolean changePassword(int accountId, String oldPassword, String newPassword);

    Optional<Student> getStudentProfile(int accountId);
}
