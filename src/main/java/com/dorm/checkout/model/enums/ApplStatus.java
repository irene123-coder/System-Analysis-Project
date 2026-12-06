package com.dorm.checkout.model.enums;

public enum ApplStatus {
    PENDING("待審核"),
    RETURNED("已退回"),
    ONSITE_CHECK_REQUIRED("需現場檢查"),
    READY_TO_RETURN_KEY("待歸還鑰匙"),
    APPROVED("已核准結案");

    private final String description;

    ApplStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
