package com.controlaccess.models;

public enum EquipmentBrand {
    CONTROL_ID("Control iD"),
    HIKVISION("Hikvision");

    private final String description;

    EquipmentBrand(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
