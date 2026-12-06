package com.dorm.checkout.repository;

import com.dorm.checkout.model.*;
import com.dorm.checkout.model.enums.ApplStatus;
import com.dorm.checkout.model.enums.BedStatus;
import com.dorm.checkout.model.enums.ReturnReason;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class MockDataRepository {

    private final Map<String, CheckOutApplication> applications = new LinkedHashMap<>();
    private DormitoryManager defaultManager;

    @PostConstruct
    public void initData() {
        // 1. 初始化宿舍、房間、床位與管理員
        Dorm dorm = new Dorm("D01", "第一男生宿舍");
        Room room101 = new Room("101");
        Bed bed1 = new Bed("101-A"); bed1.setBedStatus(BedStatus.OCCUPIED);
        Bed bed2 = new Bed("101-B"); bed2.setBedStatus(BedStatus.OCCUPIED);
        Bed bed3 = new Bed("101-C"); bed3.setBedStatus(BedStatus.OCCUPIED);
        Bed bed4 = new Bed("101-D"); bed4.setBedStatus(BedStatus.OCCUPIED);
        room101.setBeds(Arrays.asList(bed1, bed2, bed3, bed4));
        dorm.setRooms(Collections.singletonList(room101));

        defaultManager = new DormitoryManager("M001", "王大明", dorm);

        // 2. 初始化學生與床位綁定
        Student s1 = new Student("S1101", "陳小明", "ming@univ.edu.tw");
        s1.setBed(bed1); bed1.setStudent(s1);

        Student s2 = new Student("S1102", "林小華", "hua@univ.edu.tw");
        s2.setBed(bed2); bed2.setStudent(s2);

        Student s3 = new Student("S1103", "張小美", "mei@univ.edu.tw");
        s3.setBed(bed3); bed3.setStudent(s3);

        Student s4 = new Student("S1104", "李大同", "tong@univ.edu.tw");
        s4.setBed(bed4); bed4.setStudent(s4);

        // 3. 建立 4 筆不同狀態的退宿申請假資料（使用 Unsplash 示意圖）
        CheckOutApplication app1 = new CheckOutApplication("APP-001", s1, bed1,
                Arrays.asList("https://images.unsplash.com/photo-1555854877-bab0e564b8d5?w=600"));
        // 預設即為 PENDING（適合測試：初審通過、退件、或要求現場檢查）

        CheckOutApplication app2 = new CheckOutApplication("APP-002", s2, bed2,
                Arrays.asList("https://images.unsplash.com/photo-1513694203232-719a280e022f?w=600"));
        app2.requireOnsiteCheck("照片中書桌角落似乎有明顯刮痕，需現場確認");
        app2.setReviewer(defaultManager);
        // 狀態為 ONSITE_CHECK_REQUIRED（適合測試：提交現場檢查結果）

        CheckOutApplication app3 = new CheckOutApplication("APP-003", s3, bed3,
                Arrays.asList("https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?w=600"));
        app3.passCheck();
        app3.setReviewer(defaultManager);
        // 狀態為 READY_TO_RETURN_KEY（適合測試：歸還鑰匙並結案）

        CheckOutApplication app4 = new CheckOutApplication("APP-004", s4, bed4,
                Arrays.asList("https://images.unsplash.com/photo-1584622650111-993a426fbf0a?w=600"));
        app4.returnAppli(Arrays.asList(ReturnReason.TRASH_NOT_REMOVED, ReturnReason.FLOOR_NOT_CLEANED));
        app4.setReviewer(defaultManager);
        // 狀態為 RETURNED（展示已退件狀態）

        save(app1);
        save(app2);
        save(app3);
        save(app4);
    }

    public List<CheckOutApplication> findAll() {
        return new ArrayList<>(applications.values());
    }

    public Optional<CheckOutApplication> findById(String id) {
        return Optional.ofNullable(applications.get(id));
    }

    public void save(CheckOutApplication app) {
        applications.put(app.getApplicationID(), app);
    }

    public DormitoryManager getDefaultManager() {
        return defaultManager;
    }
}