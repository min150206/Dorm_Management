package com.dorm.service.impl;

import com.dorm.dao.ContractDAO;
import com.dorm.dao.RequestDAO;
import com.dorm.dao.StudentDAO;
import com.dorm.dao.impl.ContractDAOImpl;
import com.dorm.dao.impl.RequestDAOImpl;
import com.dorm.dao.impl.StudentDAOImpl;
import com.dorm.db.TransactionManager;
import com.dorm.exception.ServiceException;
import com.dorm.model.Request;
import com.dorm.model.enums.RequestStatus;
import com.dorm.model.enums.RequestType;
import com.dorm.model.enums.Role;
import com.dorm.service.RequestService;
import com.dorm.util.Session;
import com.dorm.util.ValidationUtils;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class RequestServiceImpl implements RequestService {

    private final RequestDAO requestDao;
    private final ContractDAO contractDao;
    private final StudentDAO studentDao;

    public RequestServiceImpl() {
        this(new RequestDAOImpl(), new ContractDAOImpl(), new StudentDAOImpl());
    }

    public RequestServiceImpl(RequestDAO requestDao, ContractDAO contractDao, StudentDAO studentDao) {
        this.requestDao = requestDao;
        this.contractDao = contractDao;
        this.studentDao = studentDao;
    }

    @Override
    public Request submitRequest(String studentId, int roomId, RequestType requestType, String title, String description) {
        ValidationUtils.checkStudentOwnership(studentId, studentDao);
        RequestType validType = requestType != null ? requestType : RequestType.REPAIR;
        String validTitle = ValidationUtils.requireText(title, "Title", 255);
        String validDesc = ValidationUtils.requireText(description, "Description", 4000);

        try {
            boolean hasActiveRoomContract = contractDao.findActiveByStudentId(studentId).stream()
                    .anyMatch(c -> c.getRoomId() == roomId && !c.getEndDate().toLocalDate().isBefore(LocalDate.now()));
            if (!hasActiveRoomContract) {
                throw new ServiceException("Student does not have an active contract for this room.");
            }

            return requestDao.save(new Request(null, studentId, roomId, validType, validTitle, validDesc,
                    RequestStatus.PENDING, new Timestamp(System.currentTimeMillis()), null, null));
        } catch (SQLException e) {
            throw new ServiceException("Failed to submit request: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Request> getRequestById(int id) {
        Session.requireLogin();
        try {
            Optional<Request> request = requestDao.findById(id);
            request.ifPresent(r -> ValidationUtils.checkStudentOwnership(r.getStudentId(), studentDao));
            return request;
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch request: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Request> getRequestsByStudent(String studentId) {
        ValidationUtils.checkStudentOwnership(studentId, studentDao);
        try {
            return requestDao.findByStudentId(studentId);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch student requests: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Request> getRequestsByRoom(int roomId) {
        ValidationUtils.checkRoomAccess(roomId, studentDao, contractDao);
        try {
            return requestDao.findByRoomId(roomId);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch room requests: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Request> getRequestsByType(RequestType type) {
        Session.requireManager();
        if (type == null) {
            throw new ServiceException("Request type is required.");
        }
        try {
            return requestDao.findByType(type);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch requests by type: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Request> getRequestsByStatus(RequestStatus status) {
        Session.requireManager();
        if (status == null) {
            throw new ServiceException("Request status is required.");
        }
        try {
            return requestDao.findByStatus(status);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch requests by status: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Integer> getRoomIdsWithOpenRequests() {
        Session.requireManager();
        try {
            if (Session.getAccount().getRole() == Role.STAFF) {
                return requestDao.findRoomIdsWithOpenRequests(RequestType.REPAIR);
            }
            return requestDao.findRoomIdsWithOpenRequests();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch rooms with open requests: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Request> getAllRequests() {
        Session.requireManager();
        try {
            if (Session.getAccount().getRole() == Role.STAFF) {
                return requestDao.findByType(RequestType.REPAIR);
            }
            return requestDao.findAll();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch requests: " + e.getMessage(), e);
        }
    }

    @Override
    public Request resolveRequest(int id, int resolverAccountId, RequestStatus status) {
        Session.requireManager();
        if (resolverAccountId != Session.getAccount().getId()) {
            throw new ServiceException("Resolver ID must match currently logged-in account.");
        }
        if (status != RequestStatus.PROCESSING
                && status != RequestStatus.RESOLVED
                && status != RequestStatus.REJECTED) {
            throw new ServiceException("Status must be PROCESSING, RESOLVED, or REJECTED.");
        }

        return TransactionManager.execute(() -> {
            Request request = requestDao.findById(id)
                    .orElseThrow(() -> new ServiceException("Request not found."));
            if (Session.getAccount().getRole() == Role.STAFF && request.getRequestType() != RequestType.REPAIR) {
                throw new ServiceException("Staff can only process repair requests.");
            }
            if (request.getRequestStatus() == RequestStatus.RESOLVED
                    || request.getRequestStatus() == RequestStatus.REJECTED) {
                throw new ServiceException("Request has already been finalized.");
            }

            boolean closed = status == RequestStatus.RESOLVED || status == RequestStatus.REJECTED;
            request.setRequestStatus(status);
            request.setResolvedTime(closed ? new Timestamp(System.currentTimeMillis()) : null);
            request.setResolvedBy(closed ? resolverAccountId : null);
            return requestDao.update(request);
        });
    }
}
