package com.controlaccess.services;

import com.controlaccess.models.Equipment;

public interface EquipmentSchemaService {

    void createSchemaForEquipment(Equipment equipment);

    void dropSchemaForEquipment(Equipment equipment);

    boolean schemaExists(Equipment equipment);
}
