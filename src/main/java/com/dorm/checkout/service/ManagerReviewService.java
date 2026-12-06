package com.dorm.checkout.service;

import com.dorm.checkout.model.CheckOutApplication;
import com.dorm.checkout.model.enums.ReturnReason;
import com.dorm.checkout.repository.MockDataRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ManagerReviewService {

    private final MockDataRepository repository;

    public ManagerReviewService(MockDataRepository repository) {
        this.repository = repository;
    }

    public List<CheckOutApplication> getAllApplications() {
        return repository.findAll();
    }

    public CheckOutApplication passCheck(String id) {
        CheckOutApplication app = getApplicationOrThrow(id);
        app.passCheck();
        app.setReviewer(repository.getDefaultManager());
        repository.save(app);
        return app;
    }

    public CheckOutApplication returnApplication(String id, List<ReturnReason> reasons) {
        CheckOutApplication app = getApplicationOrThrow(id);
        app.returnAppli(reasons);
        app.setReviewer(repository.getDefaultManager());
        repository.save(app);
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
        app.submitOnsiteCheckResult(hasDamage, evidPhotoUrls);
        app.setReviewer(repository.getDefaultManager());
        repository.save(app);
        return app;
    }

    public CheckOutApplication returnKey(String id, boolean isKeyLost) {
        CheckOutApplication app = getApplicationOrThrow(id);
        app.returnKey(isKeyLost);
        app.setReviewer(repository.getDefaultManager());
        repository.save(app);
        return app;
    }

    private CheckOutApplication getApplicationOrThrow(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("找不到退宿申請單：" + id));
    }
}