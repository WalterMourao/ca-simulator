package com.controlaccess.services;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.repositories.EquipmentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class EquipmentServiceSchemaLifecycleTest {

    @Autowired
    private EquipmentService equipmentService;

    @Autowired
    private EquipmentSchemaService schemaService;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @BeforeEach
    @AfterEach
    void cleanup() {
        equipmentRepository.findByPort(29095).ifPresent(e -> {
            schemaService.dropSchemaForEquipment(e);
            equipmentRepository.delete(e);
        });
        equipmentRepository.findByPort(29096).ifPresent(e -> {
            schemaService.dropSchemaForEquipment(e);
            equipmentRepository.delete(e);
        });
    }

    @Test
    @DisplayName("Caminho Feliz: Criar equipamento provisiona schema e softDelete remove o schema")
    void testSaveAndSoftDeleteLifecycle() {
        Equipment eq = new Equipment();
        eq.setName("Catraca Portaria Lifecycle");
        eq.setBrand(EquipmentBrand.CONTROL_ID);
        eq.setType(EquipmentType.TURNSTILE);
        eq.setPort(29095);
        eq.setActive(true);

        Equipment saved = equipmentService.saveEquipment(eq);
        assertNotNull(saved.getId());
        assertTrue(schemaService.schemaExists(saved), "Schema deve existir após salvar equipamento");

        equipmentService.softDelete(saved.getId());
        assertFalse(schemaService.schemaExists(saved), "Schema deve ser removido após soft delete");
    }

    @Test
    @DisplayName("Exceção 1: Porta duplicada impede criação de equipamento e schema")
    void testDuplicatePortException() {
        Equipment eq1 = new Equipment();
        eq1.setName("Catraca 1");
        eq1.setBrand(EquipmentBrand.CONTROL_ID);
        eq1.setType(EquipmentType.TURNSTILE);
        eq1.setPort(29096);
        equipmentService.saveEquipment(eq1);

        Equipment eq2 = new Equipment();
        eq2.setName("Catraca 2");
        eq2.setBrand(EquipmentBrand.CONTROL_ID);
        eq2.setType(EquipmentType.TURNSTILE);
        eq2.setPort(29096);

        assertThrows(IllegalArgumentException.class, () -> equipmentService.saveEquipment(eq2));
    }

    @Test
    @DisplayName("Exceção 2: findById com equipamento inexistente lança IllegalArgumentException")
    void testFindByIdNotFoundException() {
        assertThrows(IllegalArgumentException.class, () -> equipmentService.findById(999999L));
    }

    @Test
    @DisplayName("Exceção 3: softDelete com equipamento inexistente lança IllegalArgumentException")
    void testSoftDeleteNotFoundException() {
        assertThrows(IllegalArgumentException.class, () -> equipmentService.softDelete(999999L));
    }
}
