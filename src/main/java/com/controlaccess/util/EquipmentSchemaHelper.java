package com.controlaccess.util;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;

public final class EquipmentSchemaHelper {

    private EquipmentSchemaHelper() {
    }

    public static String getSchemaName(Equipment equipment) {
        if (equipment == null || equipment.getId() == null) {
            throw new IllegalArgumentException("Equipamento inválido para geração de schema.");
        }
        return getSchemaName(equipment.getBrand(), equipment.getId());
    }

    public static String getSchemaName(EquipmentBrand brand, Long equipmentId) {
        if (brand == null || equipmentId == null) {
            throw new IllegalArgumentException("Marca e ID do equipamento são obrigatórios.");
        }
        String brandNormalized = brand.name().trim();
        return brandNormalized + "-" + equipmentId;
    }

    public static String getEscapedSchemaName(Equipment equipment) {
        return "\"" + getSchemaName(equipment) + "\"";
    }

    public static String getEscapedSchemaName(EquipmentBrand brand, Long equipmentId) {
        return "\"" + getSchemaName(brand, equipmentId) + "\"";
    }

    public static String getQualifiedTable(Equipment equipment, String tableName) {
        return getEscapedSchemaName(equipment) + ".\"" + tableName + "\"";
    }

    public static String getQualifiedTable(EquipmentBrand brand, Long equipmentId, String tableName) {
        return getEscapedSchemaName(brand, equipmentId) + ".\"" + tableName + "\"";
    }
}
