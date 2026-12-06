package com.dorm.checkout.model;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnore;

public class Student {

    // 類別圖中定義的私有屬性 (Private Attributes "-")
    private String studentID;
    private String name;
    private String email;

    // 類別圖中的關聯屬性 (Associations & Multiplicity)
    // 對應 Bed (0..1) is assigned to Student (0..1)：未分配或已退宿時可為 null
    private Bed bed;

    // 對應 Student (1..1) has CheckOutApplication (0..*)：一位學生可有多筆退宿申請紀錄
    @JsonIgnore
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

    // Getters & Setters
    public String getStudentID() {return studentID;}
    public void setStudentID(String studentID) {this.studentID = studentID;}

    public String getName() {return name;}
    public void setName(String name) {this.name = name;}

    public String getEmail() {return email;}
    public void setEmail(String email) {this.email = email;}

    public Bed getBed() { return bed; }
    public void setBed(Bed bed) { this.bed = bed; }

    public List<CheckOutApplication> getCheckOutApplications() {return checkOutApplications;}
    public void setCheckOutApplications(List<CheckOutApplication> checkOutApplications) {this.checkOutApplications = checkOutApplications;}
}
