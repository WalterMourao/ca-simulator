package com.controlaccess.controllers.controlId;

import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.controlId.ControlIdObjectRecord;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.controlId.ControlIdObjectSchemaRepository;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

public class ControlIdObjectTabsValidationTest extends BaseE2ETest {

    @MockBean
    private ControlIdObjectSchemaRepository objectSchemaRepository;

    @MockBean
    private EquipmentRepository equipmentRepository;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(10L);
        equipment.setName("Control iD Teste Abas");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.FACIAL_READER);
        equipment.setActive(true);

        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(equipment));
    }

    @Test
    @DisplayName("Caminho Feliz: Consultar schema e salvar com atributos válidos")
    void testHappyPathSchemaAndSave() {
        // Consultar schema de users
        APIResponse schemaResponse = get("/controlid-objects/schema?objectType=users");
        assertEquals(200, schemaResponse.status());
        assertTrue(schemaResponse.text().contains("\"objectType\":\"users\""));
        assertTrue(schemaResponse.text().contains("\"name\""));

        when(objectSchemaRepository.save(eq(equipment), eq("users"), any())).thenReturn(
                ControlIdObjectRecord.builder().id(101L).object("users").content("{\"name\":\"Ana\",\"registration\":\"123\"}").build()
        );

        // Salvar payload válido
        APIResponse saveResponse = apiContext.post("/controlid-objects/save?equipmentId=10&objectType=users", RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setData("{\"name\":\"Ana\",\"registration\":\"123\"}"));
        assertEquals(200, saveResponse.status());
        assertTrue(saveResponse.text().contains("\"success\":true"));
        assertTrue(saveResponse.text().contains("\"id\":101"));
    }

    @Test
    @DisplayName("Exceção 1: Rejeitar campo proibido para o objeto específico")
    void testExceptionDisallowedField() {
        APIResponse response = apiContext.post("/controlid-objects/save?equipmentId=10&objectType=users", RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setData("{\"name\":\"Ana\",\"campo_proibido_teste\":\"invalido\"}"));
        assertEquals(400, response.status());
        assertTrue(response.text().contains("\"success\":false"));
        assertTrue(response.text().contains("Campo não permitido para o objeto 'users'"));
    }

    @Test
    @DisplayName("Exceção 2: Rejeitar JSON sintaticamente malformado")
    void testExceptionMalformedJson() {
        APIResponse response = apiContext.post("/controlid-objects/save?equipmentId=10&objectType=users", RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setData("{\"name\": \"Ana\", quebrada"));
        assertEquals(400, response.status());
        assertTrue(response.text().contains("\"success\":false"));
        assertTrue(response.text().contains("JSON malformado ou inválido"));
    }

    @Test
    @DisplayName("Exceção 3: Rejeitar salvamento para tipo de objeto não catalogado na Control iD")
    void testExceptionUnknownObject() {
        APIResponse response = apiContext.post("/controlid-objects/save?equipmentId=10&objectType=objeto_fantasma", RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setData("{\"name\": \"Teste\"}"));
        assertEquals(400, response.status());
        assertTrue(response.text().contains("\"success\":false"));
        assertTrue(response.text().contains("Tipo de objeto Control iD não suportado"));
    }
}
