package com.dorm.checkout.service;

import com.dorm.checkout.model.CheckOutApplication;
import com.dorm.checkout.model.Dorm;
import com.dorm.checkout.model.Student;
import com.dorm.checkout.model.enums.ReturnReason;
import com.dorm.checkout.repository.MockDataRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ManagerReviewService {

    private static final Logger log = LoggerFactory.getLogger(ManagerReviewService.class);

    private final MockDataRepository repository;

    public ManagerReviewService(MockDataRepository repository) {
        this.repository = repository;
    }

    public List<CheckOutApplication> getAllApplications() {
        return repository.findAll();
    }

    public CheckOutApplication getApplicationById(String id) {
        return getApplicationOrThrow(id);
    }

    public List<CheckOutApplication> getApplicationsByStudentId(String studentID) {
        if (studentID == null || studentID.isBlank()) {
            return repository.findAll();
        }
        String normalizedId = studentID.trim();
        repository.findStudentById(normalizedId)
                .orElseThrow(() -> new NoSuchElementException("查無住宿資料：" + normalizedId));
        return repository.findByStudentId(normalizedId);
    }

    public Dorm getDefaultDorm() {
        return repository.getDefaultDorm();
    }

    public boolean hasStudentGateAccess(String studentID) {
        Dorm dorm = repository.getDefaultDorm();
        if (dorm == null) {
            return false;
        }
        return dorm.hasGateAccess(studentID);
    }

    public CheckOutApplication passCheck(String id) {
        CheckOutApplication app = getApplicationOrThrow(id);
        app.passCheck();
        app.setReviewer(repository.getDefaultManager());
        repository.save(app);

        if (app.getStudent() != null) {
            log.info("[通知模擬] 已通知學生 {} ({})：退宿初審通過，請攜帶實體鑰匙至宿舍管理室歸還。",
                    app.getStudent().getName(), app.getStudent().getEmail());
        }
        return app;
    }

    public CheckOutApplication returnApplication(String id, List<ReturnReason> reasons) {
        CheckOutApplication app = getApplicationOrThrow(id);
        app.returnAppli(reasons);
        app.setReviewer(repository.getDefaultManager());
        repository.save(app);

        if (app.getStudent() != null) {
            log.info("[通知模擬] 已通知學生 {} ({})：退宿申請已退回，原因：{}",
                    app.getStudent().getName(), app.getStudent().getEmail(), reasons);
        }
        return app;
    }

    public CheckOutApplication requireOnsiteCheck(String id, String note) {
        CheckOutApplication app = getApplicationOrThrow(id);
        app.requireOnsiteCheck(note);
        app.setReviewer(repository.getDefaultManager());
        repository.save(app);
        return app;
    }

    public CheckOutApplication submitOnsiteCheckResult(String id, boolean hasDamage, List<String> evidPhotoUrls) {
        CheckOutApplication app = getApplicationOrThrow(id);
        List<String> validPhotoUrls = (evidPhotoUrls == null)
                ? List.of()
                : evidPhotoUrls.stream()
                        .filter(url -> url != null && !url.isBlank())
                        .map(String::trim)
                        .toList();
        if (hasDamage && validPhotoUrls.isEmpty()) {
            throw new IllegalArgumentException("確認設備有人為損毀時，必須至少上傳一張現場舉證照片");
        }
        app.submitOnsiteCheckResult(hasDamage, validPhotoUrls);
        app.setReviewer(repository.getDefaultManager());
        repository.save(app);

        if (app.getStudent() != null) {
            log.info("[通知模擬] 已通知學生 {} ({})：現場檢查已完成（損壞狀態：{}），請前往管理室歸還鑰匙。",
                    app.getStudent().getName(), app.getStudent().getEmail(), hasDamage ? "有損壞" : "無損壞");
        }
        return app;
    }

    public CheckOutApplication returnKey(String id, boolean isKeyLost) {
        CheckOutApplication app = getApplicationOrThrow(id);
        app.returnKey(isKeyLost);
        app.setReviewer(repository.getDefaultManager());

        Student student = app.getStudent();
        if (student != null) {
            student.setBed(null);
            Dorm dorm = repository.getDefaultDorm();
            if (dorm != null) {
                boolean revoked = dorm.updateGateAccess(student.getStudentID());
                log.info("[門禁更新] 宿舍 {} 已註銷學生 {} 門禁權限（原具權限：{}）",
                        dorm.getDormID(), student.getStudentID(), revoked);
            }
            log.info("[通知模擬] 已寄送退宿完成通知信給 {} ({})，核准時間：{}，鑰匙遺失：{}",
                    student.getName(), student.getEmail(), app.getApplicationApprovedTime(), isKeyLost);
        }

        repository.save(app);
        return app;
    }

    private CheckOutApplication getApplicationOrThrow(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("找不到退宿申請單：" + id));
    }
}
