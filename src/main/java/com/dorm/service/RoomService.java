package com.dorm.service;

import com.dorm.model.Room;
import com.dorm.model.RoomType;
import com.dorm.model.enums.Gender;
import com.dorm.model.enums.RoomStatus;
import java.util.List;
import java.util.Optional;

public interface RoomService {

    List<RoomType> getAllRoomTypes();

    Optional<RoomType> getRoomTypeById(int roomTypeId);

    Room addRoom(int roomTypeId, String roomNumber, String building, Gender roomGender);

    Optional<Room> getRoomById(int roomId);

    List<Room> getAllRooms();

    List<Room> getRoomsByBuilding(String building);

    List<Room> getRoomsByStatus(RoomStatus status);

    List<Room> getAvailableRooms();

    List<Room> getAvailableRoomsByGender(Gender gender);

    Room updateRoom(Room room);

    boolean deleteRoom(int roomId);
}
