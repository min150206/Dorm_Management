package com.dorm.service;

import com.dorm.model.Request;
import com.dorm.model.enums.RequestStatus;
import com.dorm.model.enums.RequestType;
import java.util.List;
import java.util.Optional;

public interface RequestService {

    Request submitRequest(String studentId, int roomId, RequestType requestType, String title, String description);

    Optional<Request> getRequestById(int requestId);

    List<Request> getRequestsByStudent(String studentId);

    List<Request> getRequestsByRoom(int roomId);

    List<Request> getRequestsByType(RequestType type);

    List<Request> getRequestsByStatus(RequestStatus status);

    List<Integer> getRoomIdsWithOpenRequests();

    List<Request> getAllRequests();

    Request resolveRequest(int requestId, int resolverAccountId, RequestStatus newStatus);
}
