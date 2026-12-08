package com.dorm.checkout.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.List;

/**
 * Room（寢室）— CRC ID: 4, Associated Use Case: 2 (Process check-out)
 *
 * A dormitory room that belongs to a dorm building and contains beds.
 * Dorm has-parts Room; Room has-parts Bed.
 */
public class Room {
    private String roomNumber;
    private Dorm dorm;
    
    @JsonIgnore
    private List<Bed> beds;                      // 1..* has-parts

    public Room() {
        this.beds = new ArrayList<>();
    }

    public Room(String roomNumber) {
        this();
        this.roomNumber = roomNumber;
    }

    // --- Getters and Setters ---
    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public Dorm getDorm() { return dorm; }
    public void setDorm(Dorm dorm) { this.dorm = dorm; }
    
    public List<Bed> getBeds() { return beds; }
    public void setBeds(List<Bed> beds) { this.beds = beds; }
}
