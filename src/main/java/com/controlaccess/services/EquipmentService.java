package com.controlaccess.services;

import com.controlaccess.models.Equipment;
import java.util.List;

public interface EquipmentService {
    Equipment saveEquipment(Equipment equipment);
    List<Equipment> findAllActive();
    Equipment findById(Long id);
    Equipment updateEquipment(Long id, Equipment equipment);
    void softDelete(Long id);
}
