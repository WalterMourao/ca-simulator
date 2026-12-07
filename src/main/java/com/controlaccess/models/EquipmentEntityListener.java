package com.controlaccess.models;

import com.controlaccess.services.EquipmentSchemaService;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PostRemove;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
public class EquipmentEntityListener {

    private static EquipmentSchemaService schemaService;

    @Autowired
    public void setSchemaService(@Lazy EquipmentSchemaService schemaService) {
        EquipmentEntityListener.schemaService = schemaService;
    }

    @PostPersist
    public void onPostPersist(Equipment equipment) {
        if (schemaService != null && equipment.getId() != null && equipment.getBrand() != null) {
            try {
                schemaService.createSchemaForEquipment(equipment);
            } catch (Exception e) {
                // ignore or log
            }
        }
    }

    @PostRemove
    public void onPostRemove(Equipment equipment) {
        if (schemaService != null && equipment.getId() != null && equipment.getBrand() != null) {
            try {
                schemaService.dropSchemaForEquipment(equipment);
            } catch (Exception e) {
                // ignore or log
            }
        }
    }
}
