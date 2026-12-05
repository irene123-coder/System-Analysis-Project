package com.dorm.checkout.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Room（寢室）— CRC ID: 4, Associated Use Case: 2 (Process check-out)
 *
 * A dormitory room that belongs to a dorm building and contains beds.
 * Dorm has-parts Room; Room has-parts Bed.
 */
public class Room {

    
    private Long roomID;
    private String roomNumber;
    private Integer capacity;

    
    private List<Bed> beds;                      // 1..* has-parts

    public Room() {
        this.beds = new ArrayList<>();
    }

    public Room(Long roomID, String roomNumber, Integer capacity) {
        this();
        this.roomID = roomID;
        this.roomNumber = roomNumber;
        this.capacity = capacity;
    }

    // --- 核心方法 (對應 Sequence Diagram) ---

    /**
     * 提供寢室資訊（Sequence Diagram 訊息 5）
     *
     * @return 房號
     */
    public String getRoomInfo() {
        return roomNumber;
    }

    /**
     * 提供某學生的床位資訊（Sequence Diagram 訊息 4）
     *
     * @param studentID 學號
     * @return 該學生入住的床位；學生不住在這間寢室時回傳 null
     */
    public Bed getBedInfo(String studentID) {
        for (Bed bed : beds) {
            if (bed.isOccupiedBy(studentID)) {
                return bed;
            }
        }
        return null;
    }

    /**
     * 新增床位到寢室（建立假資料時使用），不可超過寢室容量
     */
    public void addBed(Bed bed) {
        if (bed == null) {
            throw new IllegalArgumentException("床位不可為 null");
        }
        if (capacity != null && beds.size() >= capacity) {
            throw new IllegalStateException(
                String.format("寢室 %s 容量為 %d 床，無法再新增床位", roomNumber, capacity)
            );
        }
        beds.add(bed);
    }

    // --- Getters and Setters ---

    public Long getRoomID() { return roomID; }
    public void setRoomID(Long roomID) { this.roomID = roomID; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }

    public List<Bed> getBeds() { return beds; }
    public void setBeds(List<Bed> beds) { this.beds = beds; }
}