package com.dorm.checkout.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

public class DormitoryManager {

    // --- 類別屬性 (對應 Class Diagram) ---
    private String managerID;
    private String name;

    // --- 關聯物件 (對應 Class Diagram 多重性) ---
    @JsonIgnoreProperties({"rooms", "authorizedStudentIDs"})
    private Dorm dorm;          // 1..1 manages

    // --- 建構子 ---
    public DormitoryManager(){

    }

    public DormitoryManager(String managerID, String name) {
        this.managerID = managerID;
        this.name = name;
    }

    public DormitoryManager(String managerID, String name, Dorm dorm) {
        this.managerID = managerID;
        this.name = name;
        this.dorm = dorm;
    }

    // --- Getters and Setters (供 Spring Boot 序列化成 JSON 給前端使用) ---

    public String getManagerID() { return managerID; }
    public void setManagerID(String managerID) { this.managerID = managerID; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Dorm getDorm() { return dorm; }
    public void setDorm(Dorm dorm) { this.dorm = dorm; }
}
