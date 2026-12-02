package com.dorm.service.impl;

import com.dorm.dao.RoomDAO;
import com.dorm.dao.RoomTypeDAO;
import com.dorm.dao.impl.RoomDAOImpl;
import com.dorm.dao.impl.RoomTypeDAOImpl;
import com.dorm.db.TransactionManager;
import com.dorm.exception.ServiceException;
import com.dorm.model.Room;
import com.dorm.model.RoomType;
import com.dorm.model.enums.Gender;
import com.dorm.model.enums.RoomStatus;
import com.dorm.service.RoomService;
import com.dorm.util.Session;
import com.dorm.util.ValidationUtils;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class RoomServiceImpl implements RoomService {

    private final RoomDAO roomDao;
    private final RoomTypeDAO roomTypeDao;

    public RoomServiceImpl() {
        this(new RoomDAOImpl(), new RoomTypeDAOImpl());
    }

    public RoomServiceImpl(RoomDAO roomDao, RoomTypeDAO roomTypeDao) {
        this.roomDao = roomDao;
        this.roomTypeDao = roomTypeDao;
    }

    private RoomStatus computeRoomStatus(Room room, int capacity) {
        if (room.getRoomStatus() == RoomStatus.MAINTENANCE) {
            return RoomStatus.MAINTENANCE;
        }
        return room.getCurrentOccupancy() >= capacity ? RoomStatus.FULL : RoomStatus.AVAILABLE;
    }

    @Override
    public List<RoomType> getAllRoomTypes() {
        Session.requireLogin();
        try {
            return roomTypeDao.findAll();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch room types: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<RoomType> getRoomTypeById(int id) {
        Session.requireLogin();
        try {
            return roomTypeDao.findById(id);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch room type: " + e.getMessage(), e);
        }
    }

    @Override
    public Room addRoom(int roomTypeId, String roomNumber, String building, Gender roomGender) {
        Session.requireAdmin();
        String validNumber = ValidationUtils.requireText(roomNumber, "Room number", 20).toUpperCase(Locale.ROOT);
        String validBuilding = ValidationUtils.requireText(building, "Building", 20).toUpperCase(Locale.ROOT);
        if (roomGender == null) {
            throw new ServiceException("Room gender is required.");
        }

        try {
            if (!roomTypeDao.existsById(roomTypeId)) {
                throw new ServiceException("Room type does not exist.");
            }
            boolean duplicate = roomDao.findByBuilding(validBuilding).stream()
                    .anyMatch(r -> r.getRoomNumber().equalsIgnoreCase(validNumber));
            if (duplicate) {
                throw new ServiceException("Room " + validNumber + " already exists in building " + validBuilding + ".");
            }
            return roomDao.save(new Room(null, roomTypeId, validNumber, validBuilding, roomGender, 0, RoomStatus.AVAILABLE));
        } catch (SQLException e) {
            throw new ServiceException("Failed to add room: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Room> getRoomById(int id) {
        Session.requireLogin();
        try {
            return roomDao.findById(id);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch room: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Room> getAllRooms() {
        Session.requireLogin();
        try {
            return roomDao.findAll();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch rooms: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Room> getRoomsByBuilding(String building) {
        Session.requireLogin();
        try {
            return roomDao.findByBuilding(building);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch rooms by building: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Room> getRoomsByStatus(RoomStatus status) {
        Session.requireLogin();
        if (status == null) {
            throw new ServiceException("Room status is required.");
        }
        try {
            return roomDao.findByStatus(status);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch rooms by status: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Room> getAvailableRooms() {
        Session.requireLogin();
        try {
            return roomDao.findAvailableRooms();
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch available rooms: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Room> getAvailableRoomsByGender(Gender gender) {
        Session.requireLogin();
        if (gender == null) {
            throw new ServiceException("Gender is required.");
        }
        try {
            return roomDao.findAvailableByGender(gender);
        } catch (SQLException e) {
            throw new ServiceException("Failed to fetch available rooms by gender: " + e.getMessage(), e);
        }
    }

    @Override
    public Room updateRoom(Room room) {
        Session.requireAdmin();
        if (room == null || room.getId() == null) {
            throw new ServiceException("Room information is required.");
        }
        room.setBuilding(ValidationUtils.requireText(room.getBuilding(), "Building", 20).toUpperCase(Locale.ROOT));
        room.setRoomNumber(ValidationUtils.requireText(room.getRoomNumber(), "Room number", 20).toUpperCase(Locale.ROOT));
        if (room.getRoomGender() == null) {
            throw new ServiceException("Room gender is required.");
        }
        if (room.getRoomStatus() == null) {
            throw new ServiceException("Room status is required.");
        }

        return TransactionManager.execute(() -> {
            Room current = roomDao.findById(room.getId())
                    .orElseThrow(() -> new ServiceException("Room not found."));
            RoomType type = roomTypeDao.findById(room.getRoomTypeId())
                    .orElseThrow(() -> new ServiceException("Room type not found."));
            if (current.getCurrentOccupancy() > 0 && current.getRoomGender() != room.getRoomGender()) {
                throw new ServiceException("Cannot change room gender while residents are living in the room.");
            }
            boolean duplicate = roomDao.findByBuilding(room.getBuilding()).stream()
                    .anyMatch(r -> !r.getId().equals(room.getId())
                            && r.getRoomNumber().equalsIgnoreCase(room.getRoomNumber()));
            if (duplicate) {
                throw new ServiceException("Room " + room.getRoomNumber() + " already exists in building " + room.getBuilding() + ".");
            }

            room.setCurrentOccupancy(current.getCurrentOccupancy());
            if (room.getCurrentOccupancy() > type.getCapacity()) {
                throw new ServiceException("Current occupancy exceeds new room type capacity.");
            }
            room.setRoomStatus(computeRoomStatus(room, type.getCapacity()));
            return roomDao.update(room);
        });
    }

    @Override
    public boolean deleteRoom(int id) {
        Session.requireAdmin();
        try {
            Optional<Room> room = roomDao.findById(id);
            if (room.isEmpty()) {
                return false;
            }
            if (room.get().getCurrentOccupancy() > 0) {
                throw new ServiceException("Cannot delete a room that currently has residents.");
            }
            return roomDao.deleteById(id);
        } catch (SQLException e) {
            throw new ServiceException("Cannot delete room because it is referenced by existing contracts or requests.", e);
        }
    }
}
