package com.controlaccess.controllers.controlId;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.controlId.ControlIdObjectRecord;
import com.controlaccess.repositories.controlId.*;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.EquipmentStateService;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.controlId.ControlIdSessionManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;


public class ControlIdSimulationGenericObjectsTest extends com.controlaccess.e2e.BaseE2ETest {

    
    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private SimulationEngineService simulationEngineService;

    @MockBean
    private EquipmentStateService equipmentStateService;

    @MockBean
    private UserSchemaRepository userSchemaRepository;

    @MockBean
    private GroupSchemaRepository groupSchemaRepository;

    @MockBean
    private UserGroupSchemaRepository userGroupSchemaRepository;

    @MockBean
    private AccessRuleSchemaRepository accessRuleSchemaRepository;

    @MockBean
    private GroupAccessRuleSchemaRepository groupAccessRuleSchemaRepository;

    @MockBean
    private TimeZoneSchemaRepository timeZoneSchemaRepository;

    @MockBean
    private TimeSpanSchemaRepository timeSpanSchemaRepository;

    @MockBean
    private AccessRuleTimeZoneSchemaRepository accessRuleTimeZoneSchemaRepository;

    @MockBean
    private ControlIdObjectSchemaRepository objectSchemaRepository;

    @MockBean
    private ControlIdSessionManager sessionManager;

    @MockBean
    private com.controlaccess.services.controlId.ControlIdObjectSyncHelper objectSyncHelper;

    @MockBean
    private com.controlaccess.services.controlId.ControlIdReportService reportService;

    private Equipment equipment;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(1L);
        equipment.setName("Control iD Catraca Genérica");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);

        when(sessionManager.isValidSession(any(), any())).thenReturn(true);
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
    }

    @Test
    @DisplayName("Caminho Feliz: CRUD genérico para objetos da documentação oficial (cards, holidays, access_logs)")
    void testGenericObjectsCrudHappyPath() throws Exception {
        Long eqId = equipment.getId();

        // 1. Criar cards via create_objects.fcgi
        ControlIdObjectRecord savedCard = ControlIdObjectRecord.builder().id(42L).object("cards").content("{\"value\":99887766,\"user_id\":10}").build();
        when(objectSchemaRepository.save(eq(equipment), eq("cards"), any())).thenReturn(savedCard);

        Map<String, Object> createCardsReq = Map.of(
                "object", "cards",
                "values", List.of(
                        Map.of("value", 99887766, "user_id", 10)
                )
        );

        APIResponse response = post("/equipment/" + eqId + "/create_objects.fcgi", objectMapper.writeValueAsString(createCardsReq));
        assertEquals(200, response.status());

        // 2. Carregar cards via load_objects.fcgi
        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("cards"), any())).thenReturn(List.of(Map.of("id", 42L, "value", 99887766, "user_id", 10)));

        Map<String, Object> loadCardsReq = Map.of(
                "object", "cards"
        );

        APIResponse response2 = post("/equipment/" + eqId + "/load_objects.fcgi", objectMapper.writeValueAsString(loadCardsReq));
        assertEquals(200, response2.status());

        // 3. Criar holidays via create_objects.fcgi
        ControlIdObjectRecord savedHoliday = ControlIdObjectRecord.builder().id(101L).object("holidays").content("{\"name\":\"Ano Novo\"}").build();
        when(objectSchemaRepository.save(eq(equipment), eq("holidays"), any())).thenReturn(savedHoliday);

        Map<String, Object> createHolidaysReq = Map.of(
                "object", "holidays",
                "values", List.of(
                        Map.of("name", "Ano Novo", "day", 1, "month", 1)
                )
        );

        APIResponse response3 = post("/equipment/" + eqId + "/create_objects.fcgi", objectMapper.writeValueAsString(createHolidaysReq));
        assertEquals(200, response3.status());

        // 4. Modificar cards via modify_objects.fcgi com where
        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("cards"), any())).thenReturn(List.of(Map.of("id", 42L, "value", 99887766)));
        when(objectSchemaRepository.updateContent(eq(equipment), eq(42L), eq("cards"), any())).thenReturn(1);

        Map<String, Object> modifyCardsReq = Map.of(
                "object", "cards",
                "values", List.of(Map.of("value", 11223344)),
                "where", Map.of("cards", Map.of("value", 99887766))
        );

        APIResponse response4 = post("/equipment/" + eqId + "/modify_objects.fcgi", objectMapper.writeValueAsString(modifyCardsReq));
        assertEquals(200, response4.status());

        // 5. Destruir holidays via destroy_objects.fcgi
        when(objectSchemaRepository.deleteByObjectAndFilter(eq(equipment), eq("holidays"), any())).thenReturn(1);

        Map<String, Object> destroyHolidaysReq = Map.of(
                "object", "holidays",
                "where", Map.of("holidays", Map.of("name", "Ano Novo"))
        );

        APIResponse response5 = post("/equipment/" + eqId + "/destroy_objects.fcgi", objectMapper.writeValueAsString(destroyHolidaysReq));
        assertEquals(200, response5.status());
    }

    @Test
    @DisplayName("Exceção 1: Enviar payload com values nulo ou vazio deve retornar 400 Bad Request")
    void testCreateObjectsWithEmptyValues() throws Exception {
        Long eqId = equipment.getId();

        Map<String, Object> emptyReq = Map.of(
                "object", "cards",
                "values", List.of()
        );

        APIResponse response = post("/equipment/" + eqId + "/create_objects.fcgi", objectMapper.writeValueAsString(emptyReq));
        assertEquals(400, response.status());
    }

    @Test
    @DisplayName("Exceção 2: Simulação parada/serviço indisponível deve retornar 503 Service Unavailable")
    void testSimulationOfflineReturns503() throws Exception {
        Long eqId = equipment.getId();
        when(simulationEngineService.isRunning(eqId)).thenReturn(false);

        Map<String, Object> loadReq = Map.of("object", "cards");

        APIResponse response = post("/equipment/" + eqId + "/load_objects.fcgi", objectMapper.writeValueAsString(loadReq));
        assertEquals(503, response.status());
    }

    @Test
    @DisplayName("Exceção 3: Equipamento inexistente deve retornar 404 Not Found")
    void testNonExistentEquipmentReturns404() throws Exception {
        when(equipmentService.findById(9999999L)).thenReturn(null);

        Map<String, Object> loadReq = Map.of("object", "cards");

        APIResponse response = post("/equipment/9999999/load_objects.fcgi", objectMapper.writeValueAsString(loadReq));
        assertEquals(404, response.status());
    }
}
