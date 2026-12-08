package com.dorm.checkout.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.List;

public class Dorm {
    private String dormID;
    private String dormName;

    @JsonIgnore
    private List<Room> rooms = new ArrayList<>();

    public Dorm() {}

    public Dorm(String dormID, String dormName) {
        this.dormID = dormID;
        this.dormName = dormName;
    }

    public String getDormID() { return dormID; }
    public void setDormID(String dormID) { this.dormID = dormID; }

    public String getDormName() { return dormName; }
    public void setDormName(String dormName) { this.dormName = dormName; }

    public List<Room> getRooms() { return rooms; }
    public void setRooms(List<Room> rooms) { this.rooms = rooms; }
}