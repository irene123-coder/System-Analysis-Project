package com.dorm.checkout.model;

import com.dorm.checkout.model.enums.BedStatus;

/**
 * Bed（床位）— a part of a Room (Room has-parts Bed).
 *
 * Holds which student occupies the bed and the bed's status.
 * CheckOutApplication.returnKey() calls releaseBed() or markDamaged()
 * when a check-out is approved.
 */
public class Bed {

    // --- 類別屬性 ---
    private String bedID;
    private String bedNumber;
    private BedStatus bedStatus;

    // --- 關聯物件 ---
    private Student occupant;                    // 0..1 occupies

    // --- 建構子 ---
    public Bed() {
        this.bedStatus = BedStatus.AVAILABLE;
    }

    public Bed(String bedID, String bedNumber) {
        this();
        this.bedID = bedID;
        this.bedNumber = bedNumber;
    }

    // --- 核心方法 ---

    /**
     * 分配學生入住（入住流程、假資料建立時使用）
     * 狀態轉換：AVAILABLE -> OCCUPIED
     */
    public void assignStudent(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("入住的學生不可為 null");
        }
        validateStatus(BedStatus.AVAILABLE, "分配學生入住");
        this.occupant = student;
        this.bedStatus = BedStatus.OCCUPIED;
    }

    /**
     * 退宿後釋放床位（無損壞）
     * 狀態轉換：OCCUPIED -> AVAILABLE
     */
    public void releaseBed() {
        validateStatus(BedStatus.OCCUPIED, "釋放床位");
        this.occupant = null;
        this.bedStatus = BedStatus.AVAILABLE;
    }

    /**
     * 退宿後標記設備損壞（現場檢查發現損壞）
     * 狀態轉換：OCCUPIED -> DAMAGED
     */
    public void markDamaged() {
        validateStatus(BedStatus.OCCUPIED, "標記床位損壞");
        this.occupant = null;
        this.bedStatus = BedStatus.DAMAGED;
    }

    /**
     * 判斷此床位是否由指定學號的學生入住（Room.getBedInfo 使用）
     */
    public boolean isOccupiedBy(String studentID) {
        return studentID != null
                && occupant != null
                && studentID.equals(occupant.getStudentID());
    }

    // 狀態檢核輔助方法
    private void validateStatus(BedStatus expectedStatus, String actionName) {
        if (this.bedStatus != expectedStatus) {
            throw new IllegalStateException(
                String.format("床位 %s 目前狀態為 %s，無法「%s」（預期狀態：%s）",
                    this.bedNumber, this.bedStatus, actionName, expectedStatus)
            );
        }
    }

    // --- Getters and Setters ---

    public String getBedID() { return bedID; }
    public void setBedID(String bedID) { this.bedID = bedID; }

    public String getBedNumber() { return bedNumber; }
    public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }

    public BedStatus getBedStatus() { return bedStatus; }
    public void setBedStatus(BedStatus bedStatus) { this.bedStatus = bedStatus; }

    public Student getOccupant() { return occupant; }
    public void setOccupant(Student occupant) { this.occupant = occupant; }
}
