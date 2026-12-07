package com.controlaccess.models;

public enum EquipmentType {
    TURNSTILE("Catraca"),
    FACIAL_READER("Leitor Facial");

    private final String description;

    EquipmentType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
