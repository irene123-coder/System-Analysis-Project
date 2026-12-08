package com.dorm.checkout.model;

import com.dorm.checkout.model.enums.BedStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Bed（床位）— a part of a Room (Room has-parts Bed).
 *
 * Holds which student occupies the bed and the bed's status.
 * CheckOutApplication.returnKey() calls releaseBed() or markDamaged()
 * when a check-out is approved.
 */
public class Bed {

    // --- 類別屬性 ---
    private String bedNumber;
    private BedStatus bedStatus;
    private Room room;

    // --- 關聯物件 ---
    @JsonIgnore
    private Student student;                    // 0..1 occupies

    // --- 建構子 ---
    public Bed() {
        this.bedStatus = BedStatus.AVAILABLE;
    }

    public Bed(String bedNumber) {
        this();
        this.bedNumber = bedNumber;
    }

    // --- 核心方法 ---

    /**
     * 退宿後釋放床位（無損壞）
     * 狀態轉換：OCCUPIED -> AVAILABLE
     */
    public void releaseBed() {
        this.student = null;
        // 床位沒損壞，才可釋放可用
        if(this.bedStatus != BedStatus.DAMAGED)
        {
            this.bedStatus = BedStatus.AVAILABLE;
        } 
    }

    /**
     * 退宿後標記設備損壞（現場檢查發現損壞）
     * 狀態轉換：OCCUPIED -> DAMAGED
     */
    public void markDamaged() {
        this.student = null;
        this.bedStatus = BedStatus.DAMAGED;
    }

    // --- Getters and Setters ---
    public String getBedNumber() { return bedNumber; }
    public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }

    public BedStatus getBedStatus() { return bedStatus; }
    public void setBedStatus(BedStatus bedStatus) { this.bedStatus = bedStatus; }

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }
    
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
}
