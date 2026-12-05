package com.dorm.checkout.model;
import java.util.ArrayList;
import java.util.List;

public class Student {

    // 類別圖中定義的私有屬性 (Private Attributes "-")
    private String studentID;
    private String name;
    private String email;

    // 類別圖中的關聯屬性 (Associations & Multiplicity)
    // 對應 Bed (0..1) is assigned to Student (0..1)：未分配或已退宿時可為 null
    private Bed assignedBed;

    // 對應 Student (1..1) has CheckOutApplication (0..*)：一位學生可有多筆退宿申請紀錄
    private List<CheckOutApplication> checkOutApplications;

    // 建構子
    public Student() {
        this.checkOutApplications = new ArrayList<>();
    }

    public Student(String studentID, String name, String email) {
        this.studentID = studentID;
        this.name = name;
        this.email = email;
        this.checkOutApplications = new ArrayList<>();
    }

    /**
     * 分配床位給學生（維護 0..1 關聯）
     */
    public void assignBed(Bed bed) {
        this.assignedBed = bed;
    }

    /**
     * 退宿完成後解除床位綁定
     */
    public void clearAssignedBed() {
        this.assignedBed = null;
    }

    /**
     * 新增一筆退宿申請紀錄（維護 0..* 關聯）
     */
    public void addCheckOutApplication(CheckOutApplication application) {
        if (application != null && !this.checkOutApplications.contains(application)) {
            this.checkOutApplications.add(application);
        }
    }

    /**
     * 取得最新一筆退宿申請（方便管理員查詢審核狀態）
     */
    public CheckOutApplication getLatestCheckOutApplication() {
        if (checkOutApplications.isEmpty()) {
            return null;
        }
        return checkOutApplications.get(checkOutApplications.size() - 1);
    }

    // Getters & Setters（落實封裝 Encapsulation，供其他類別存取私有屬性）
    public String getStudentID() {
        return studentID;
    }

    public void setStudentID(String studentID) {
        this.studentID = studentID;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Bed getAssignedBed() {
        return assignedBed;
    }

    public List<CheckOutApplication> getCheckOutApplications() {
        return checkOutApplications;
    }

    //測試用
    @Override
    public String toString() {
        return "Student{" +
                "studentID='" + studentID + '\'' +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", assignedBed=" + (assignedBed != null ? assignedBed.getBedNumber() : "None") +
                ", applicationCount=" + checkOutApplications.size() +
                '}';
    }
}
