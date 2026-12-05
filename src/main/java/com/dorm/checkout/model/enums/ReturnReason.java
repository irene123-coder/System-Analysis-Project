package com.dorm.checkout.model.enums;

public enum ReturnReason {
    FLOOR_NOT_CLEANED("地板未清潔乾淨"),
    TRASH_NOT_REMOVED("垃圾未清空"),
    MATTRESS_DIRTY("床墊髒污"),
    UNCLEAR_PHOTO("上傳照片模糊不清"),
    OTHER("其他原因");

    private final String description;

    ReturnReason(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
