package com.controlaccess.controllers.hikvision;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.hikvision.HikvisionObjectRecord;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionObjectSchemaRepository;
import com.controlaccess.services.EquipmentSchemaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class HikvisionObjectManagementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private EquipmentSchemaService equipmentSchemaService;

    @Autowired
    private HikvisionObjectSchemaRepository objectSchemaRepository;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        List<Equipment> existing = equipmentRepository.findAll();
        for (Equipment e : existing) {
            if (EquipmentBrand.HIKVISION.equals(e.getBrand())) {
                equipment = e;
                break;
            }
        }

        if (equipment == null) {
            equipment = new Equipment();
            equipment.setName("Hikvision Web Test Device");
            equipment.setBrand(EquipmentBrand.HIKVISION);
            equipment.setPort(9096);
            equipment.setType(EquipmentType.FACIAL_READER);
            equipment.setActive(true);
            equipment = equipmentRepository.save(equipment);
        }

        equipmentSchemaService.createSchemaForEquipment(equipment);
    }

    @Test
    @DisplayName("US5 - Renderiza index da página de Objetos Hikvision")
    void testIndexPage() throws Exception {
        mockMvc.perform(get("/hikvision/objects")
                        .param("equipmentId", equipment.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-objects/index"))
                .andExpect(model().attributeExists("equipments"));
    }

    @Test
    @DisplayName("US5 - Retorna fragmento de lista de itens por tipo de objeto via HTMX")
    void testGetItemsFragment() throws Exception {
        objectSchemaRepository.save(equipment, "door", Map.of("doorId", 1, "status", 1));

        mockMvc.perform(get("/hikvision/objects/items")
                        .param("equipmentId", equipment.getId().toString())
                        .param("objectType", "door"))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-objects/fragments/object_list"))
                .andExpect(model().attributeExists("items"));
    }

    @Test
    @DisplayName("US5 - Salva objeto com JSON válido")
    void testSaveValidObject() throws Exception {
        String jsonPayload = "{\"doorId\": 1, \"status\": 2, \"lastCommand\": \"alwaysOpen\"}";

        mockMvc.perform(post("/hikvision/objects/save")
                        .param("equipmentId", equipment.getId().toString())
                        .param("objectType", "door")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.id", notNullValue()));

        List<HikvisionObjectRecord> doors = objectSchemaRepository.findByObject(equipment, "door");
        org.junit.jupiter.api.Assertions.assertFalse(doors.isEmpty());
    }

    @Test
    @DisplayName("US5 - Falha ao salvar com JSON malformado")
    void testSaveInvalidJson() throws Exception {
        String invalidJson = "{ invalid_json: 123 ";

        mockMvc.perform(post("/hikvision/objects/save")
                        .param("equipmentId", equipment.getId().toString())
                        .param("objectType", "door")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.error", containsString("JSON")));
    }

    @Test
    @DisplayName("US5 - Exclui objeto por ID")
    void testDeleteObject() throws Exception {
        HikvisionObjectRecord saved = objectSchemaRepository.save(equipment, "door", Map.of("doorId", 99, "status", 1));

        mockMvc.perform(delete("/hikvision/objects/delete")
                        .param("equipmentId", equipment.getId().toString())
                        .param("objectType", "door")
                        .param("id", saved.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));

        org.junit.jupiter.api.Assertions.assertTrue(objectSchemaRepository.findById(equipment, saved.getId()).isEmpty());
    }
}
