package com.controlaccess.controllers.controlId;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.controlId.*;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.EquipmentStateService;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.controlId.ControlIdObjectSyncHelper;
import com.controlaccess.services.controlId.ControlIdReportService;
import com.controlaccess.services.controlId.ControlIdSessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


public class ControlIdDestroyObjectsTest extends com.controlaccess.e2e.BaseE2ETest {

    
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
    private ControlIdObjectSyncHelper objectSyncHelper;

    @MockBean
    private ControlIdReportService reportService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(1L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setName("Control iD Device");

        when(sessionManager.isValidSession(any(), any())).thenReturn(true);
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
    }

    @Test
    @DisplayName("Caminho feliz: deve excluir objetos encontrados pelo filtro e retornar contagem real de changes")
    void testDestroyObjectsSuccess() throws Exception {
        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("users"), any()))
                .thenReturn(List.of(
                        Map.of("id", 101, "name", "Walter White"),
                        Map.of("id", 102, "name", "Walter White Jr.")
                ));
        when(objectSchemaRepository.deleteByObjectAndFilter(eq(equipment), eq("users"), any())).thenReturn(2);

        String json = """
                {
                    "object": "users",
                    "where": {
                        "users": {"name": "Walter White"}
                    }
                }
                """;

        APIResponse response = post("/equipment/1/destroy_objects.fcgi", json);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("2"));

        verify(objectSyncHelper).syncLegacyDelete(equipment, "users", 101L);
        verify(objectSyncHelper).syncLegacyDelete(equipment, "users", 102L);
    }

    @Test
    @DisplayName("Caminho feliz: quando nenhum objeto coincide com o filtro, deve retornar changes = 0")
    void testDestroyObjectsNoMatches() throws Exception {
        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("users"), any()))
                .thenReturn(List.of());

        String json = """
                {
                    "object": "users",
                    "where": {
                        "users": {"name": "Inexistente"}
                    }
                }
                """;

        APIResponse response = post("/equipment/1/destroy_objects.fcgi", json);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("0"));
    }

    @Test
    @DisplayName("Exceção 1: deve retornar HTTP 400 quando 'object' estiver ausente ou vazio")
    void testDestroyObjectsMissingObject() throws Exception {
        String json = """
                {
                    "object": "",
                    "where": {}
                }
                """;

        APIResponse response = post("/equipment/1/destroy_objects.fcgi", json);
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
    }

    @Test
    @DisplayName("Exceção 2: deve retornar HTTP 404 quando equipamento não existir")
    void testDestroyObjectsEquipmentNotFound() throws Exception {
        when(equipmentService.findById(999L)).thenReturn(null);

        String json = """
                {
                    "object": "users",
                    "where": {}
                }
                """;

        APIResponse response = post("/equipment/999/destroy_objects.fcgi", json);
        assertEquals(404, response.status());
    }

    @Test
    @DisplayName("Exceção 3: deve retornar HTTP 503 quando simulação estiver parada")
    void testDestroyObjectsSimulationStopped() throws Exception {
        when(simulationEngineService.isRunning(1L)).thenReturn(false);

        String json = """
                {
                    "object": "users",
                    "where": {}
                }
                """;

        APIResponse response = post("/equipment/1/destroy_objects.fcgi", json);
        assertEquals(503, response.status());
    }
}
