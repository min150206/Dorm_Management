package com.dorm.service.impl;

import com.dorm.dao.AccountDAO;
import com.dorm.dao.ContractDAO;
import com.dorm.dao.StudentDAO;
import com.dorm.dao.impl.AccountDAOImpl;
import com.dorm.dao.impl.ContractDAOImpl;
import com.dorm.dao.impl.StudentDAOImpl;
import com.dorm.db.TransactionManager;
import com.dorm.exception.ServiceException;
import com.dorm.model.Account;
import com.dorm.model.Student;
import com.dorm.model.enums.Gender;
import com.dorm.model.enums.Role;
import com.dorm.service.StudentService;
import com.dorm.util.Session;
import com.dorm.util.ValidationUtils;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class StudentServiceImpl implements StudentService {

    private final StudentDAO studentDao;
    private final AccountDAO accountDao;
    private final ContractDAO contractDao;

    public StudentServiceImpl() {
        this(new StudentDAOImpl(), new AccountDAOImpl(), new ContractDAOImpl());
    }

    public StudentServiceImpl(StudentDAO studentDao, AccountDAO accountDao, ContractDAO contractDao) {
        this.studentDao = studentDao;
        this.accountDao = accountDao;
        this.contractDao = contractDao;
    }

    @Override
    public Optional<Student> getStudentById(String id) {
        ValidationUtils.checkStudentOwnership(id, studentDao);
        try {
            return studentDao.findById(id);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch student: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Student> getAllStudents() {
        Session.requireManager();
        try {
            return studentDao.findAll();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch students: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Student> searchStudentsByName(String name) {
        Session.requireManager();
        try {
            return studentDao.searchByName(name == null ? "" : name);
        } catch (SQLException e) {
            throw new ServiceException("Failed to search students: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Student> getStudentsByGender(Gender gender) {
        Session.requireManager();
        if (gender == null) {
            throw new ServiceException("Gender is required.");
        }
        try {
            return studentDao.findByGender(gender);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch students by gender: " + e.getMessage(), e);
        }
    }

    @Override
    public Student updateStudent(Student student) {
        if (student == null || student.getId() == null) {
            throw new ServiceException("Student information is required.");
        }
        ValidationUtils.checkStudentOwnership(student.getId(), studentDao);
        String name = ValidationUtils.requireText(student.getFullName(), "Full name", 255);
        ValidationUtils.requirePhone(student.getPhone());
        if (student.getGender() == null) {
            throw new ServiceException("Gender is required.");
        }

        try {
            Student existing = studentDao.findById(student.getId())
                    .orElseThrow(() -> new ServiceException("Student not found."));
            student.setAccountId(existing.getAccountId());
            student.setFullName(name);
            return studentDao.update(student);
        } catch (SQLException e) {
            throw new ServiceException("Failed to update student: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteStudent(String studentId) {
        Session.requireManager();
        String validId = ValidationUtils.requireText(studentId, "Student ID", 10);
        return TransactionManager.execute(() -> {
            Optional<Student> student = studentDao.findById(validId);
            if (student.isEmpty()) {
                return false;
            }
            if (!contractDao.findActiveByStudentId(validId).isEmpty()) {
                throw new ServiceException("Cannot delete a student who currently lives in a room. Check them out first.");
            }
            if (!contractDao.findByStudentId(validId).isEmpty()) {
                throw new ServiceException("Cannot delete student because historical contract records exist.");
            }

            boolean deleted = studentDao.deleteById(validId);
            Integer accountId = student.get().getAccountId();
            if (deleted && accountId != null) {
                Optional<Account> account = accountDao.findById(accountId);
                if (account.isPresent() && account.get().getRole() == Role.STUDENT) {
                    accountDao.deleteById(accountId);
                }
            }
            return deleted;
        });
    }

    @Override
    public List<Student> getStudentsWithoutRoom() {
        Session.requireManager();
        try {
            return studentDao.findWithoutActiveContract();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch students without room: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Student> getResidentsOfRoom(int roomId) {
        ValidationUtils.checkRoomAccess(roomId, studentDao, contractDao);
        try {
            return studentDao.findActiveResidentsByRoomId(roomId);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch room residents: " + e.getMessage(), e);
        }
    }
}
