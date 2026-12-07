package com.dorm.checkout.repository;

import com.dorm.checkout.model.*;
import com.dorm.checkout.model.enums.BedStatus;
import com.dorm.checkout.model.enums.ReturnReason;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

@Repository
public class MockDataRepository {

    private final Map<String, CheckOutApplication> applications = new LinkedHashMap<>();
    private final Map<String, Student> students = new LinkedHashMap<>();
    private DormitoryManager defaultManager;

    @PostConstruct
    public void initData() {
        applications.clear();
        students.clear();

        Dorm dorm = new Dorm("D01", "第一男生宿舍");

        Room room101 = new Room("101");
        Bed bed1 = new Bed("101-A"); bed1.setBedStatus(BedStatus.OCCUPIED);
        Bed bed2 = new Bed("101-B"); bed2.setBedStatus(BedStatus.OCCUPIED);
        Bed bed3 = new Bed("101-C"); bed3.setBedStatus(BedStatus.OCCUPIED);
        Bed bed4 = new Bed("101-D"); bed4.setBedStatus(BedStatus.OCCUPIED);
        room101.setBeds(Arrays.asList(bed1, bed2, bed3, bed4));

        Room room102 = new Room("102");
        Bed bed5 = new Bed("102-A"); bed5.setBedStatus(BedStatus.OCCUPIED);
        Bed bed6 = new Bed("102-B"); bed6.setBedStatus(BedStatus.OCCUPIED);
        Bed bed7 = new Bed("102-C"); bed7.setBedStatus(BedStatus.OCCUPIED);
        Bed bed8 = new Bed("102-D"); bed8.setBedStatus(BedStatus.OCCUPIED);
        room102.setBeds(Arrays.asList(bed5, bed6, bed7, bed8));

        dorm.addRoom(room101);
        dorm.addRoom(room102);
        defaultManager = new DormitoryManager("M001", "王大明", dorm);

        Student s1 = registerStudent("S1101", "陳小明", "ming@univ.edu.tw", bed1, dorm);
        Student s2 = registerStudent("S1102", "林小華", "hua@univ.edu.tw", bed2, dorm);
        Student s3 = registerStudent("S1103", "張小美", "mei@univ.edu.tw", bed3, dorm);
        Student s4 = registerStudent("S1104", "李大同", "tong@univ.edu.tw", bed4, dorm);
        Student s5 = registerStudent("S1105", "王建國", "guo@univ.edu.tw", bed5, dorm);
        Student s6 = registerStudent("S1106", "周雅婷", "ting@univ.edu.tw", bed6, dorm);
        Student s7 = registerStudent("S1107", "吳宗憲", "xian@univ.edu.tw", bed7, dorm);
        Student s8 = registerStudent("S1108", "蔡依林", "jolin@univ.edu.tw", bed8, dorm);

        List<String> fiveCheckPhotos = Arrays.asList(
                "https://images.unsplash.com/photo-1555854877-bab0e564b8d5?w=600",
                "https://images.unsplash.com/photo-1513694203232-719a280e022f?w=600",
                "https://images.unsplash.com/photo-1595526114035-0d45ed16cfbf?w=600",
                "https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?w=600",
                "https://images.unsplash.com/photo-1584622650111-993a426fbf0a?w=600"
        );

        CheckOutApplication app1 = new CheckOutApplication("APP-001", s1, bed1, new ArrayList<>(fiveCheckPhotos));
        CheckOutApplication app2 = new CheckOutApplication("APP-002", s2, bed2, new ArrayList<>(fiveCheckPhotos));
        CheckOutApplication app3 = new CheckOutApplication("APP-003", s3, bed3, new ArrayList<>(fiveCheckPhotos));
        CheckOutApplication app4 = new CheckOutApplication("APP-004", s4, bed4, new ArrayList<>(fiveCheckPhotos));
        CheckOutApplication app5 = new CheckOutApplication("APP-005", s5, bed5, new ArrayList<>(fiveCheckPhotos));

        CheckOutApplication app6 = new CheckOutApplication("APP-006", s6, bed6, new ArrayList<>(fiveCheckPhotos));
        app6.requireOnsiteCheck("照片中書桌角落似乎有明顯刮痕，需現場確認");
        app6.setReviewer(defaultManager);

        CheckOutApplication app7 = new CheckOutApplication("APP-007", s7, bed7, new ArrayList<>(fiveCheckPhotos));
        app7.passCheck();
        app7.setReviewer(defaultManager);

        CheckOutApplication app8 = new CheckOutApplication("APP-008", s8, bed8, new ArrayList<>(fiveCheckPhotos));
        app8.returnAppli(Arrays.asList(ReturnReason.TRASH_NOT_REMOVED, ReturnReason.FLOOR_NOT_CLEANED));
        app8.setReviewer(defaultManager);

        save(app1);
        save(app2);
        save(app3);
        save(app4);
        save(app5);
        save(app6);
        save(app7);
        save(app8);
    }

    private Student registerStudent(String studentID, String name, String email, Bed bed, Dorm dorm) {
        Student student = new Student(studentID, name, email);
        student.setBed(bed);
        bed.setStudent(student);
        dorm.updateGateAccess(studentID, true);
        students.put(studentID, student);
        return student;
    }

    public List<CheckOutApplication> findAll() {
        return new ArrayList<>(applications.values());
    }

    public Optional<CheckOutApplication> findById(String id) {
        return Optional.ofNullable(applications.get(id));
    }

    public List<CheckOutApplication> findByStudentId(String studentID) {
        if (studentID == null || studentID.isBlank()) {
            return List.of();
        }
        return applications.values().stream()
                .filter(app -> app.getStudent() != null
                        && studentID.equalsIgnoreCase(app.getStudent().getStudentID()))
                .collect(Collectors.toList());
    }

    public Optional<Student> findStudentById(String studentID) {
        if (studentID == null || studentID.isBlank()) {
            return Optional.empty();
        }
        return students.values().stream()
                .filter(s -> studentID.equalsIgnoreCase(s.getStudentID()))
                .findFirst();
    }

    public void save(CheckOutApplication app) {
        applications.put(app.getApplicationID(), app);
        if (app.getStudent() != null) {
            List<CheckOutApplication> studentApps = app.getStudent().getCheckOutApplications();
            boolean exists = studentApps.stream()
                    .anyMatch(existing -> app.getApplicationID().equals(existing.getApplicationID()));
            if (!exists) {
                studentApps.add(app);
            }
        }
    }

    public DormitoryManager getDefaultManager() {
        return defaultManager;
    }

    public Dorm getDefaultDorm() {
        return defaultManager != null ? defaultManager.getDorm() : null;
    }
}
