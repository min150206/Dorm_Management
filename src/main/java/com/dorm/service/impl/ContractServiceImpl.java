package com.dorm.service.impl;

import com.dorm.dao.AccountDAO;
import com.dorm.dao.ContractDAO;
import com.dorm.dao.RoomDAO;
import com.dorm.dao.RoomTypeDAO;
import com.dorm.dao.StudentDAO;
import com.dorm.dao.impl.AccountDAOImpl;
import com.dorm.dao.impl.ContractDAOImpl;
import com.dorm.dao.impl.RoomDAOImpl;
import com.dorm.dao.impl.RoomTypeDAOImpl;
import com.dorm.dao.impl.StudentDAOImpl;
import com.dorm.db.TransactionManager;
import com.dorm.exception.ServiceException;
import com.dorm.model.Account;
import com.dorm.model.Contract;
import com.dorm.model.Room;
import com.dorm.model.RoomType;
import com.dorm.model.Student;
import com.dorm.model.enums.ContractStatus;
import com.dorm.model.enums.RoomStatus;
import com.dorm.service.ContractService;
import com.dorm.util.Session;
import com.dorm.util.ValidationUtils;

import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class ContractServiceImpl implements ContractService {

    private final ContractDAO contractDao;
    private final RoomDAO roomDao;
    private final RoomTypeDAO roomTypeDao;
    private final StudentDAO studentDao;
    private final AccountDAO accountDao;

    public ContractServiceImpl() {
        this(new ContractDAOImpl(), new RoomDAOImpl(), new RoomTypeDAOImpl(), new StudentDAOImpl(), new AccountDAOImpl());
    }

    public ContractServiceImpl(ContractDAO contractDao, RoomDAO roomDao, RoomTypeDAO roomTypeDao,
                               StudentDAO studentDao, AccountDAO accountDao) {
        this.contractDao = contractDao;
        this.roomDao = roomDao;
        this.roomTypeDao = roomTypeDao;
        this.studentDao = studentDao;
        this.accountDao = accountDao;
    }

    @Override
    public Contract createContract(String studentId, int roomId, Date start, Date end) {
        Session.requireAdmin();
        String validStudentId = ValidationUtils.requireStudentId(studentId);
        validateDates(start, end);

        return TransactionManager.execute(() -> {
            Student student = loadEligibleStudent(validStudentId);
            if (!contractDao.findActiveByStudentId(validStudentId).isEmpty()) {
                throw new ServiceException("Student already has an active contract.");
            }
            return allocateRoom(student, roomId, start, end);
        });
    }

    @Override
    public Contract moveStudent(String studentId, int newRoomId, Date newEndDate) {
        Session.requireAdmin();
        String validStudentId = ValidationUtils.requireStudentId(studentId);
        Date today = Date.valueOf(LocalDate.now());
        validateDates(today, newEndDate);

        return TransactionManager.execute(() -> {
            Student student = loadEligibleStudent(validStudentId);
            Contract current = contractDao.findActiveByStudentId(validStudentId).stream()
                    .findFirst()
                    .orElseThrow(() -> new ServiceException("Student does not have an active contract to move from."));
            if (current.getRoomId() == newRoomId) {
                throw new ServiceException("Student is already assigned to this room.");
            }

            releaseRoomSeat(current, ContractStatus.TERMINATED);
            return allocateRoom(student, newRoomId, today, newEndDate);
        });
    }

    private void validateDates(Date start, Date end) {
        if (start == null || end == null) {
            throw new ServiceException("Start date and end date are required.");
        }
        LocalDate startLocal = start.toLocalDate();
        LocalDate endLocal = end.toLocalDate();
        LocalDate today = LocalDate.now();
        if (!endLocal.isAfter(startLocal) || endLocal.isBefore(today)) {
            throw new ServiceException("End date must be after start date and cannot be in the past.");
        }
    }

    private Student loadEligibleStudent(String studentId) throws SQLException {
        Student student = studentDao.findById(studentId)
                .orElseThrow(() -> new ServiceException("Student record not found."));
        if (student.getAccountId() != null) {
            Optional<Account> acc = accountDao.findById(student.getAccountId());
            if (acc.isPresent() && !acc.get().isActive()) {
                throw new ServiceException("Student's dorm account is deactivated.");
            }
        }
        return student;
    }

    private Contract allocateRoom(Student student, int roomId, Date start, Date end) throws SQLException {
        Room room = roomDao.findById(roomId)
                .orElseThrow(() -> new ServiceException("Room not found."));
        RoomType roomType = roomTypeDao.findById(room.getRoomTypeId())
                .orElseThrow(() -> new ServiceException("Room type not found."));

        if (student.getGender() != room.getRoomGender()) {
            throw new ServiceException("Room gender (" + room.getRoomGender()
                    + ") does not match student gender (" + student.getGender() + ").");
        }
        if (room.getRoomStatus() == RoomStatus.MAINTENANCE || room.getCurrentOccupancy() >= roomType.getCapacity()) {
            throw new ServiceException("Room is full or currently under maintenance.");
        }

        Contract contract = contractDao.save(new Contract(null, student.getStudentId(), roomId, start, end, ContractStatus.ACTIVE));
        room.setCurrentOccupancy(room.getCurrentOccupancy() + 1);
        room.setRoomStatus(room.getCurrentOccupancy() >= roomType.getCapacity() ? RoomStatus.FULL : RoomStatus.AVAILABLE);
        roomDao.update(room);
        return contract;
    }

    private void releaseRoomSeat(Contract contract, ContractStatus status) throws SQLException {
        Room room = roomDao.findById(contract.getRoomId())
                .orElseThrow(() -> new ServiceException("Associated room not found."));
        RoomType roomType = roomTypeDao.findById(room.getRoomTypeId())
                .orElseThrow(() -> new ServiceException("Room type not found."));

        contract.setContractStatus(status);
        contractDao.update(contract);

        room.setCurrentOccupancy(Math.max(0, room.getCurrentOccupancy() - 1));
        if (room.getRoomStatus() != RoomStatus.MAINTENANCE) {
            room.setRoomStatus(room.getCurrentOccupancy() >= roomType.getCapacity() ? RoomStatus.FULL : RoomStatus.AVAILABLE);
        }
        roomDao.update(room);
    }

    @Override
    public Optional<Contract> getContractById(int id) {
        Session.requireLogin();
        try {
            Optional<Contract> contract = contractDao.findById(id);
            contract.ifPresent(c -> ValidationUtils.checkStudentOwnership(c.getStudentId(), studentDao));
            return contract;
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch contract: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Contract> getContractsByStudent(String studentId) {
        ValidationUtils.checkStudentOwnership(studentId, studentDao);
        try {
            return contractDao.findByStudentId(studentId);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch student contracts: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Contract> getActiveContractByStudent(String studentId) {
        ValidationUtils.checkStudentOwnership(studentId, studentDao);
        try {
            return contractDao.findActiveByStudentId(studentId).stream().findFirst();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch active contract: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Contract> getContractsByRoom(int roomId) {
        Session.requireManager();
        try {
            return contractDao.findByRoomId(roomId);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch room contracts: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Contract> getActiveContracts() {
        Session.requireManager();
        try {
            return contractDao.findActiveContracts();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch active contracts: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Contract> getAllContracts() {
        Session.requireManager();
        try {
            return contractDao.findAll();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch contracts: " + e.getMessage(), e);
        }
    }

    @Override
    public Contract cancelContract(int id) {
        return terminateContract(id, ContractStatus.TERMINATED);
    }

    @Override
    public Contract cancelActiveContractByStudent(String studentId) {
        Session.requireAdmin();
        try {
            Contract active = contractDao.findActiveByStudentId(studentId).stream()
                    .findFirst()
                    .orElseThrow(() -> new ServiceException("Student does not have an active contract."));
            return terminateContract(active.getId(), ContractStatus.TERMINATED);
        } catch (SQLException e) {
            throw new ServiceException("Failed to check out student: " + e.getMessage(), e);
        }
    }

    @Override
    public Contract expireContract(int id) {
        return terminateContract(id, ContractStatus.EXPIRED);
    }

    private Contract terminateContract(int id, ContractStatus status) {
        Session.requireAdmin();
        return TransactionManager.execute(() -> {
            Contract contract = contractDao.findById(id)
                    .orElseThrow(() -> new ServiceException("Contract not found."));
            if (contract.getContractStatus() != ContractStatus.ACTIVE) {
                return contract;
            }
            if (status == ContractStatus.EXPIRED && !contract.getEndDate().toLocalDate().isBefore(LocalDate.now())) {
                throw new ServiceException("Contract has not passed its expiration date.");
            }
            releaseRoomSeat(contract, status);
            return contract;
        });
    }

    @Override
    public int expireOldContracts() {
        Session.requireAdmin();
        try {
            int count = 0;
            for (Contract c : contractDao.findActiveContracts()) {
                if (c.getEndDate().toLocalDate().isBefore(LocalDate.now())) {
                    expireContract(c.getId());
                    count++;
                }
            }
            return count;
        } catch (SQLException e) {
            throw new ServiceException("Failed to process expired contracts: " + e.getMessage(), e);
        }
    }
}
