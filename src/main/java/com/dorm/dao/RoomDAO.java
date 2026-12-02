package com.dorm.dao;

import com.dorm.model.Room;
import com.dorm.model.enums.Gender;
import com.dorm.model.enums.RoomStatus;
import java.sql.SQLException;
import java.util.List;

public interface RoomDAO extends GenericDAO<Room, Integer> {

    List<Room> findByBuilding(String building) throws SQLException;

    List<Room> findByStatus(RoomStatus status) throws SQLException;

    List<Room> findByRoomTypeId(int roomTypeId) throws SQLException;

    List<Room> findAvailableRooms() throws SQLException;

    List<Room> findAvailableByGender(Gender gender) throws SQLException;

    void updateOccupancy(int roomId, int newOccupancy) throws SQLException;
}
