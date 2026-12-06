package com.dorm.checkout.model;

import com.dorm.checkout.model.enums.ApplStatus;
import com.dorm.checkout.model.enums.ReturnReason;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CheckOutApplication {

    // --- 類別屬性 (對應 Class Diagram) ---
    private String applicationID;
    private ApplStatus applicationStatus;
    private List<String> photoUrls;
    private LocalDateTime appliSubmitTime;
    private List<ReturnReason> returnReasons;
    private LocalDateTime applicationApprovedTime;
    private List<String> damageEvidPhotoUrls;
    private String reqOnsiteCheckNote;
    private boolean hasDamage;
    private boolean keyLost;

    // --- 關聯物件 (對應 Class Diagram 多重性) ---
    private Student student;                     // 1..1 has
    private Bed bed;                             // 1..1 applies to
    private DormitoryManager reviewer;           // 0..1 reviews

    // --- 建構子 ---
    public CheckOutApplication() {
        this.applicationStatus = ApplStatus.PENDING;
        this.photoUrls = new ArrayList<>();
        this.returnReasons = new ArrayList<>();
        this.damageEvidPhotoUrls = new ArrayList<>();
        this.appliSubmitTime = LocalDateTime.now();
    }

    public CheckOutApplication(String applicationID, Student student, Bed bed, List<String> photoUrls) {
        this();
        this.applicationID = applicationID;
        this.student = student;
        this.bed = bed;
        if (photoUrls != null) {
            this.photoUrls = new ArrayList<>(photoUrls);
        }
    }

    // --- 核心狀態轉換方法 (對應 Class Diagram & State Diagram) ---

    /**
     * 1. 初審通過（清潔通過且無損壞）
     * 狀態轉換：PENDING -> READY_TO_RETURN_KEY
     */
    public void passCheck() {
        validateStatus(ApplStatus.PENDING, "執行初審通過");
        this.applicationStatus = ApplStatus.READY_TO_RETURN_KEY;
    }

    /**
     * 2. 退回申請（清潔未過或照片模糊）
     * 狀態轉換：PENDING -> RETURNED
     */
    public void returnAppli(List<ReturnReason> returnReasons) {
        validateStatus(ApplStatus.PENDING, "退回申請");
        if (returnReasons == null || returnReasons.isEmpty()) {
            throw new IllegalArgumentException("退回申請時必須至少提供一項退件原因 (ReturnReason)");
        }
        this.returnReasons = new ArrayList<>(returnReasons);
        this.applicationStatus = ApplStatus.RETURNED;
    }

    /**
     * 3. 要求現場檢查（照片顯示設備可能損壞）
     * 狀態轉換：PENDING -> ONSITE_CHECK_REQUIRED
     */
    public void requireOnsiteCheck(String note) {
        validateStatus(ApplStatus.PENDING, "要求現場檢查");
        this.reqOnsiteCheckNote = note;
        this.applicationStatus = ApplStatus.ONSITE_CHECK_REQUIRED;
    }

    /**
     * 4. 送出現場檢查結果
     * 狀態轉換：ONSITE_CHECK_REQUIRED -> READY_TO_RETURN_KEY
     */
    public void submitOnsiteCheckResult(boolean hasDamage, List<String> evidPhotoUrls) {
        validateStatus(ApplStatus.ONSITE_CHECK_REQUIRED, "送出現場檢查結果");
        this.hasDamage = hasDamage;
        if (evidPhotoUrls != null) {
            this.damageEvidPhotoUrls = new ArrayList<>(evidPhotoUrls);
        }
        this.applicationStatus = ApplStatus.READY_TO_RETURN_KEY;
        this.reqOnsiteCheckNote = null;
    }

    /**
     * 5. 確認歸還鑰匙並結案（連動更新床位狀態）
     * 狀態轉換：READY_TO_RETURN_KEY -> APPROVED
     */
    public void returnKey(boolean isKeyLost) {
        validateStatus(ApplStatus.READY_TO_RETURN_KEY, "歸還鑰匙結案");
        this.keyLost = isKeyLost;
        this.applicationApprovedTime = LocalDateTime.now();
        this.applicationStatus = ApplStatus.APPROVED;

        // 依據現場檢查是否有損壞，連動更新床位狀態 (Bed)
        if (this.bed != null) {
            if (this.hasDamage) {
                this.bed.markDamaged();
            } else {
                this.bed.releaseBed();
            }
        }
    }

    // 狀態檢核輔助方法，確保嚴格遵守 State Machine 路徑
    private void validateStatus(ApplStatus expectedStatus, String actionName) {
        if (this.applicationStatus != expectedStatus) {
            throw new IllegalStateException(
                String.format("目前申請單狀態為 %s，無法「%s」（預期狀態：%s）",
                    this.applicationStatus, actionName, expectedStatus)
            );
        }
    }

    // --- Getters and Setters (供 Spring Boot 序列化成 JSON 給前端使用) ---

    public String getApplicationID() { return applicationID; }
    public void setApplicationID(String applicationID) { this.applicationID = applicationID; }

    public ApplStatus getApplicationStatus() { return applicationStatus; }
    public void setApplicationStatus(ApplStatus applicationStatus) { this.applicationStatus = applicationStatus; }

    public List<String> getPhotoUrls() { return photoUrls; }
    public void setPhotoUrls(List<String> photoUrls) { this.photoUrls = photoUrls; }

    public LocalDateTime getAppliSubmitTime() { return appliSubmitTime; }
    public void setAppliSubmitTime(LocalDateTime appliSubmitTime) { this.appliSubmitTime = appliSubmitTime; }

    public List<ReturnReason> getReturnReasons() { return returnReasons; }
    public void setReturnReasons(List<ReturnReason> returnReasons) { this.returnReasons = returnReasons; }

    public LocalDateTime getApplicationApprovedTime() { return applicationApprovedTime; }
    public void setApplicationApprovedTime(LocalDateTime applicationApprovedTime) { this.applicationApprovedTime = applicationApprovedTime; }

    public List<String> getDamageEvidPhotoUrls() { return damageEvidPhotoUrls; }
    public void setDamageEvidPhotoUrls(List<String> damageEvidPhotoUrls) { this.damageEvidPhotoUrls = damageEvidPhotoUrls; }

    public String getReqOnsiteCheckNote() { return reqOnsiteCheckNote; }
    public void setReqOnsiteCheckNote(String reqOnsiteCheckNote) { this.reqOnsiteCheckNote = reqOnsiteCheckNote; }

    public boolean isHasDamage() { return hasDamage; }
    public void setHasDamage(boolean hasDamage) { this.hasDamage = hasDamage; }

    public boolean isKeyLost() { return keyLost; }
    public void setKeyLost(boolean keyLost) { this.keyLost = keyLost; }

    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }

    public Bed getBed() { return bed; }
    public void setBed(Bed bed) { this.bed = bed; }

    public DormitoryManager getReviewer() { return reviewer; }
    public void setReviewer(DormitoryManager reviewer) { this.reviewer = reviewer; }
}
