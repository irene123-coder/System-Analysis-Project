package com.dorm.checkout.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.ArrayList;
import java.util.List;

public class Dorm {

    private String dormID;
    private String dormName;
    private List<String> authorizedStudentIDs;
    private List<Room> rooms;

    public Dorm() {
        this.rooms = new ArrayList<>();
        this.authorizedStudentIDs = new ArrayList<>();
    }

    public Dorm(String dormID, String dormName) {
        this();
        this.dormID = dormID;
        this.dormName = dormName;
    }

    public Dorm(String dormID, String dormName, List<Room> rooms, List<String> authorizedStudentIDs) {
        this(dormID, dormName);
        setRooms(rooms);
        setAuthorizedStudentIDs(authorizedStudentIDs);
    }

    @JsonIgnore
    public String getDormInfo() {
        return String.format("%s (%s) - 共 %d 間寢室，目前授權門禁人數：%d",
                dormName != null ? dormName : "未命名宿舍",
                dormID != null ? dormID : "無編號",
                rooms.size(),
                authorizedStudentIDs.size());
    }

    public Room getRoom(String roomNumber) {
        if (roomNumber == null || roomNumber.isBlank()) {
            return null;
        }
        for (Room room : rooms) {
            if (room != null && roomNumber.equals(room.getRoomNumber())) {
                return room;
            }
        }
        return null;
    }

    public void addRoom(Room room) {
        if (room == null) {
            throw new IllegalArgumentException("寢室物件不得為 null");
        }
        if (room.getRoomNumber() != null && getRoom(room.getRoomNumber()) != null) {
            throw new IllegalArgumentException("宿舍 " + dormID + " 已存在房號：" + room.getRoomNumber());
        }
        this.rooms.add(room);
    }

    public boolean updateGateAccess(String studentID) {
        return updateGateAccess(studentID, false);
    }

    public boolean updateGateAccess(String studentID, boolean grantAccess) {
        validateStudentID(studentID);
        String normalized = studentID.trim();
        if (grantAccess) {
            boolean exists = authorizedStudentIDs.stream()
                    .anyMatch(id -> id.equalsIgnoreCase(normalized));
            if (!exists) {
                return authorizedStudentIDs.add(normalized);
            }
            return false;
        } else {
            return authorizedStudentIDs.removeIf(id -> id.equalsIgnoreCase(normalized));
        }
    }

    public boolean hasGateAccess(String studentID) {
        if (studentID == null || studentID.isBlank()) {
            return false;
        }
        String normalized = studentID.trim();
        return authorizedStudentIDs.stream().anyMatch(id -> id.equalsIgnoreCase(normalized));
    }

    private void validateStudentID(String studentID) {
        if (studentID == null || studentID.isBlank()) {
            throw new IllegalArgumentException("學號 (studentID) 不得為空");
        }
    }

    public String getDormID() { return dormID; }
    public void setDormID(String dormID) { this.dormID = dormID; }

    public String getDormName() { return dormName; }
    public void setDormName(String dormName) { this.dormName = dormName; }

    public List<String> getAuthorizedStudentIDs() { return authorizedStudentIDs; }
    public void setAuthorizedStudentIDs(List<String> authorizedStudentIDs) {
        this.authorizedStudentIDs = (authorizedStudentIDs != null)
                ? new ArrayList<>(authorizedStudentIDs)
                : new ArrayList<>();
    }

    public List<Room> getRooms() { return rooms; }
    public void setRooms(List<Room> rooms) {
        this.rooms = (rooms != null) ? new ArrayList<>(rooms) : new ArrayList<>();
    }
}
