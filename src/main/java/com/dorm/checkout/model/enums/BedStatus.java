package com.dorm.checkout.model.enums;

public enum BedStatus {
    AVAILABLE("空床位"),
    OCCUPIED("住宿中"),
    DAMAGED("設備損壞"),
    MAINTENANCE("維修中");

    private final String description;

    BedStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
