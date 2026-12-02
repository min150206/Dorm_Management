package com.dorm.service.impl;

import com.dorm.dao.AccountDAO;
import com.dorm.dao.StudentDAO;
import com.dorm.dao.impl.AccountDAOImpl;
import com.dorm.dao.impl.StudentDAOImpl;
import com.dorm.db.TransactionManager;
import com.dorm.exception.ServiceException;
import com.dorm.model.Account;
import com.dorm.model.Student;
import com.dorm.model.enums.Gender;
import com.dorm.model.enums.Role;
import com.dorm.service.AuthService;
import com.dorm.util.PasswordUtil;
import com.dorm.util.Session;
import com.dorm.util.ValidationUtils;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class AuthServiceImpl implements AuthService {

    private final AccountDAO accountDao;
    private final StudentDAO studentDao;

    public AuthServiceImpl() {
        this(new AccountDAOImpl(), new StudentDAOImpl());
    }

    public AuthServiceImpl(AccountDAO accountDao, StudentDAO studentDao) {
        this.accountDao = accountDao;
        this.studentDao = studentDao;
    }

    @Override
    public Optional<Account> login(String username, String password) {
        Session.logout();
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            return Optional.empty();
        }
        String normalizedUsername = username.trim().toLowerCase(Locale.ROOT);
        try {
            Optional<Account> accountOpt = accountDao.findByUsername(normalizedUsername);
            if (accountOpt.isEmpty() || !PasswordUtil.matches(password, accountOpt.get().getPassword())) {
                return Optional.empty();
            }
            Account account = accountOpt.get();
            if (!account.isActive()) {
                throw new ServiceException("Account is deactivated. Please contact an administrator.");
            }
            Session.setAccount(account);
            return Optional.of(account);
        } catch (SQLException e) {
            throw new ServiceException("Login query failed: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Account> getAllAccounts() {
        Session.requireAdmin();
        try {
            return accountDao.findAll();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch accounts: " + e.getMessage(), e);
        }
    }

    @Override
    public Account issueStudentAccount(String studentId, String password) {
        Session.requireAdmin();
        String sId = ValidationUtils.requireStudentId(studentId);
        String passwordHash = PasswordUtil.hash(password);

        return TransactionManager.execute(() -> {
            Student student = studentDao.findById(sId)
                    .orElseThrow(() -> new ServiceException("Synced student " + sId + " was not found."));
            if (student.getAccountId() != null) {
                throw new ServiceException("Student " + sId + " already has a dorm account.");
            }
            if (accountDao.usernameExists(sId)) {
                throw new ServiceException("Username " + sId + " already exists.");
            }
            Account account = accountDao.save(new Account(null, sId, passwordHash, Role.STUDENT, true));
            student.setAccountId(account.getId());
            studentDao.update(student);
            return account;
        });
    }

    @Override
    public Account registerStudent(String email, String password, String studentId,
                                   String fullName, String phone, String gender) {
        Session.requireAdmin();
        String sId = ValidationUtils.requireStudentId(studentId);
        String passwordHash = PasswordUtil.hash(password);

        return TransactionManager.execute(() -> {
            Optional<Student> existingSynced = studentDao.findById(sId);
            if (existingSynced.isPresent()) {
                Student synced = existingSynced.get();
                if (synced.getAccountId() != null) {
                    throw new ServiceException("Student " + sId + " already has a dorm account.");
                }
                if (accountDao.usernameExists(sId)) {
                    throw new ServiceException("Username " + sId + " already exists.");
                }
                Account account = accountDao.save(new Account(null, sId, passwordHash, Role.STUDENT, true));
                synced.setAccountId(account.getId());
                studentDao.update(synced);
                return account;
            }

            String mail = ValidationUtils.requireEmail(email);
            String name = ValidationUtils.requireText(fullName, "Full name", 255);
            String validPhone = ValidationUtils.requirePhone(phone);
            Gender sex;
            try {
                sex = Gender.fromString(ValidationUtils.requireText(gender, "Gender", 10));
            } catch (IllegalArgumentException e) {
                throw new ServiceException("Gender must be MALE or FEMALE.");
            }

            if (accountDao.usernameExists(sId) || studentDao.emailExists(mail)) {
                throw new ServiceException("Student ID or Email already exists.");
            }
            Account account = accountDao.save(new Account(null, sId, passwordHash, Role.STUDENT, true));
            studentDao.save(new Student(sId, account.getId(), mail, name, validPhone, sex));
            return account;
        });
    }

    @Override
    public Account registerAdmin(String username, String password) {
        String validUsername = ValidationUtils.requireUsername(username);
        String passwordHash = PasswordUtil.hash(password);

        return TransactionManager.execute(() -> {
            if (accountDao.count() > 0) {
                Session.requireAdmin();
            }
            if (accountDao.usernameExists(validUsername)) {
                throw new ServiceException("Username is already taken.");
            }
            return accountDao.save(new Account(null, validUsername, passwordHash, Role.ADMIN, true));
        });
    }

    @Override
    public Account registerStaff(String username, String password) {
        Session.requireAdmin();
        String validUsername = ValidationUtils.requireUsername(username);
        String passwordHash = PasswordUtil.hash(password);

        try {
            if (accountDao.usernameExists(validUsername)) {
                throw new ServiceException("Username is already taken.");
            }
            return accountDao.save(new Account(null, validUsername, passwordHash, Role.STAFF, true));
        } catch (SQLException e) {
            throw new ServiceException("Failed to register staff: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean setAccountActive(int accountId, boolean active) {
        Session.requireAdmin();
        if (!active && Session.getAccount().getId().equals(accountId)) {
            throw new ServiceException("You cannot deactivate your own admin account.");
        }
        try {
            return accountDao.updateActiveStatus(accountId, active);
        } catch (SQLException e) {
            throw new ServiceException("Failed to update account status: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean changePassword(int accountId, String oldPassword, String newPassword) {
        Session.requireLogin();
        if (accountId != Session.getAccount().getId()) {
            throw new ServiceException("You can only change password for your own account.");
        }
        try {
            Account account = accountDao.findById(accountId)
                    .orElseThrow(() -> new ServiceException("Account not found."));
            if (!PasswordUtil.matches(oldPassword, account.getPassword())) {
                return false;
            }
            account.setPassword(PasswordUtil.hash(newPassword));
            accountDao.update(account);
            return true;
        } catch (SQLException e) {
            throw new ServiceException("Failed to update password: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Student> getStudentProfile(int accountId) {
        Session.requireLogin();
        if (accountId != Session.getAccount().getId()) {
            Session.requireManager();
        }
        try {
            return studentDao.findByAccountId(accountId);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch student profile: " + e.getMessage(), e);
        }
    }
}
