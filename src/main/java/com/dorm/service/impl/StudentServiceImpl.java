package com.dorm.service.impl;

import com.dorm.dao.ContractDAO;
import com.dorm.dao.StudentDAO;
import com.dorm.dao.impl.ContractDAOImpl;
import com.dorm.dao.impl.StudentDAOImpl;
import com.dorm.exception.ServiceException;
import com.dorm.model.Student;
import com.dorm.model.enums.Gender;
import com.dorm.service.StudentService;
import com.dorm.util.Session;
import com.dorm.util.ValidationUtils;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class StudentServiceImpl implements StudentService {

    private final StudentDAO studentDao;
    private final ContractDAO contractDao;

    public StudentServiceImpl() {
        this(new StudentDAOImpl(), new ContractDAOImpl());
    }

    public StudentServiceImpl(StudentDAO studentDao, ContractDAO contractDao) {
        this.studentDao = studentDao;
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
    public List<Student> getStudentsWithoutAccount() {
        Session.requireAdmin();
        try {
            return studentDao.findWithoutAccount();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch students without account: " + e.getMessage(), e);
        }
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
