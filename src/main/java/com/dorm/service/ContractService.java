package com.dorm.service;

import com.dorm.model.Contract;
import java.sql.Date;
import java.util.List;
import java.util.Optional;

public interface ContractService {

    Contract createContract(String studentId, int roomId, Date startDate, Date endDate);

    // Moves a student from their current ACTIVE room to another available room
    Contract moveStudent(String studentId, int newRoomId, Date newEndDate);

    Optional<Contract> getContractById(int contractId);

    List<Contract> getContractsByStudent(String studentId);

    Optional<Contract> getActiveContractByStudent(String studentId);

    List<Contract> getContractsByRoom(int roomId);

    List<Contract> getActiveContracts();

    List<Contract> getAllContracts();

    Contract cancelContract(int contractId);

    Contract cancelActiveContractByStudent(String studentId);

    Contract expireContract(int contractId);

    int expireOldContracts();
}
