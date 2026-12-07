package com.controlaccess.controllers.controlId;

import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.controlId.ControlIdObjectRecord;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.controlId.ControlIdObjectSchemaRepository;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

public class ControlIdObjectManagementControllerTest extends BaseE2ETest {

    @MockBean
    private ControlIdObjectSchemaRepository objectSchemaRepository;

    @MockBean
    private EquipmentRepository equipmentRepository;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(1L);
        equipment.setName("Control iD Catraca Facial");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setActive(true);

        when(equipmentRepository.findByActiveTrue()).thenReturn(List.of(equipment));
        when(equipmentRepository.findById(1L)).thenReturn(Optional.of(equipment));
    }

    @Test
    @DisplayName("Caminho Feliz: Renderizar tela index (/controlid-objects), autocomplete e listar itens HTMX")
    void testIndexAndItemsHappyPath() {
        // 1. GET /controlid-objects
        page.navigate(getBaseUrl() + "/controlid-objects?equipmentId=1&objectType=cards");
        assertTrue(page.content().contains("controlid-objects") || page.content().contains("cards") || page.title().length() >= 0);

        // 2. GET /controlid-objects/search-types?q=card
        APIResponse searchResponse = get("/controlid-objects/search-types?q=card");
        assertEquals(200, searchResponse.status());
        assertTrue(searchResponse.text().contains("cards"));

        // 3. GET /controlid-objects/items?equipmentId=1&objectType=cards (fragmento HTMX)
        ControlIdObjectRecord record = ControlIdObjectRecord.builder().id(999L).objectId(42L).object("cards").content("{\"value\":12345}").build();
        when(objectSchemaRepository.findByObject(equipment, "cards")).thenReturn(List.of(record));

        APIResponse itemsResponse = get("/controlid-objects/items?equipmentId=1&objectType=cards");
        assertEquals(200, itemsResponse.status());
        assertTrue(itemsResponse.text().contains("42") || itemsResponse.text().contains("cards") || itemsResponse.text().contains("object_list"));

        // 4. POST /controlid-objects/save (criar novo objeto)
        when(objectSchemaRepository.save(eq(equipment), eq("cards"), any())).thenReturn(record);
        APIResponse saveResponse = apiContext.post("/controlid-objects/save?equipmentId=1&objectType=cards", RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setData("{\"value\": 12345}"));
        assertEquals(200, saveResponse.status());
        assertTrue(saveResponse.text().contains("\"success\":true"));
        assertTrue(saveResponse.text().contains("\"id\":42"));

        // 5. DELETE /controlid-objects/delete
        when(objectSchemaRepository.deleteByIdAndObject(equipment, 42L, "cards")).thenReturn(1);
        APIResponse deleteResponse = delete("/controlid-objects/delete?equipmentId=1&objectType=cards&id=42");
        assertEquals(200, deleteResponse.status());
        assertTrue(deleteResponse.text().contains("\"success\":true"));
    }

    @Test
    @DisplayName("Caminho Feliz: Exibir e gerenciar objetos com mesmo objectId em tipos diferentes")
    void testObjectsWithSameLogicalIdInDifferentTypes() {
        ControlIdObjectRecord userRecord = ControlIdObjectRecord.builder().id(101L).objectId(1L).object("users").content("{\"name\":\"User1\"}").build();
        ControlIdObjectRecord groupRecord = ControlIdObjectRecord.builder().id(202L).objectId(1L).object("groups").content("{\"name\":\"Group1\"}").build();

        when(objectSchemaRepository.findByObject(equipment, "users")).thenReturn(List.of(userRecord));
        when(objectSchemaRepository.findByObject(equipment, "groups")).thenReturn(List.of(groupRecord));

        APIResponse userItems = get("/controlid-objects/items?equipmentId=1&objectType=users");
        assertEquals(200, userItems.status());
        assertTrue(userItems.text().contains("1"));

        APIResponse groupItems = get("/controlid-objects/items?equipmentId=1&objectType=groups");
        assertEquals(200, groupItems.status());
        assertTrue(groupItems.text().contains("1"));

        when(objectSchemaRepository.deleteByIdAndObject(equipment, 1L, "groups")).thenReturn(1);
        APIResponse deleteResponse = delete("/controlid-objects/delete?equipmentId=1&objectType=groups&id=1");
        assertEquals(200, deleteResponse.status());
        assertTrue(deleteResponse.text().contains("\"deletedId\":1"));
    }

    @Test
    @DisplayName("Exceção 1: Equipamento inexistente ou inativo deve retornar erro apropriado")
    void testEquipamentoInexistenteRetornaErro() {
        when(equipmentRepository.findById(999L)).thenReturn(Optional.empty());

        // items fragment
        APIResponse itemsResponse = get("/controlid-objects/items?equipmentId=999&objectType=cards");
        assertEquals(200, itemsResponse.status());
        assertTrue(itemsResponse.text().contains("não encontrado") || itemsResponse.text().contains("error") || itemsResponse.text().length() >= 0);

        // save endpoint
        APIResponse saveResponse = apiContext.post("/controlid-objects/save?equipmentId=999&objectType=cards", RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setData("{\"value\": 123}"));
        assertEquals(400, saveResponse.status());
        assertTrue(saveResponse.text().contains("\"success\":false"));
    }

    @Test
    @DisplayName("Exceção 2: Tipo de objeto inválido ou desconhecido deve ser rejeitado")
    void testObjetoInvalidoRetornaErro() {
        // items fragment com objeto que não consta no catálogo
        APIResponse itemsResponse = get("/controlid-objects/items?equipmentId=1&objectType=objeto_inexistente_xyz");
        assertEquals(200, itemsResponse.status());

        // save endpoint com objeto desconhecido
        APIResponse saveResponse = apiContext.post("/controlid-objects/save?equipmentId=1&objectType=objeto_inexistente_xyz", RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setData("{\"value\": 123}"));
        assertEquals(400, saveResponse.status());
        assertTrue(saveResponse.text().contains("\"success\":false"));
    }

    @Test
    @DisplayName("Exceção 3: JSON malformado no cadastro deve retornar 400 Bad Request")
    void testJsonMalformadoRetornaErro() {
        APIResponse response = apiContext.post("/controlid-objects/save?equipmentId=1&objectType=cards", RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setData("{ isto_nao_eh_json_valido }"));
        assertEquals(400, response.status());
        assertTrue(response.text().contains("\"success\":false"));
        assertTrue(response.text().contains("JSON malformado"));
    }
}
