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
import com.controlaccess.services.controlId.ControlIdObjectSyncHelper;
import com.controlaccess.services.controlId.ControlIdReportService;
import com.controlaccess.services.controlId.ControlIdSessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


public class ControlIdCreateOrModifyObjectsTest extends com.controlaccess.e2e.BaseE2ETest {

    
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
    @DisplayName("Caminho feliz: deve criar e modificar objetos retornando contagem consolidada de changes")
    void testCreateOrModifyObjectsSuccess() throws Exception {
        when(objectSchemaRepository.save(eq(equipment), eq("users"), any()))
                .thenReturn(ControlIdObjectRecord.builder().id(10L).object("users").content("{\"name\":\"Test\"}").build());

        String json = """
                {
                    "object": "users",
                    "values": [
                        {"name": "Usuario Novo", "registration": "1001"},
                        {"id": 10, "name": "Usuario Atualizado", "registration": "1002"}
                    ]
                }
                """;

        APIResponse response = post("/equipment/1/create_or_modify_objects.fcgi", json);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("2"));

        verify(objectSyncHelper, org.mockito.Mockito.times(2))
                .syncLegacyEntity(eq(equipment), eq("users"), any(), any(), any());
    }

    @Test
    @DisplayName("Exceção 1: deve retornar HTTP 400 quando 'values' estiver ausente ou vazio")
    void testCreateOrModifyObjectsMissingValues() throws Exception {
        String json = """
                {
                    "object": "users",
                    "values": []
                }
                """;

        APIResponse response = post("/equipment/1/create_or_modify_objects.fcgi", json);
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
    }

    @Test
    @DisplayName("Exceção 2: deve retornar HTTP 400 quando 'object' estiver vazio")
    void testCreateOrModifyObjectsMissingObject() throws Exception {
        String json = """
                {
                    "object": "",
                    "values": [{"name": "Test"}]
                }
                """;

        APIResponse response = post("/equipment/1/create_or_modify_objects.fcgi", json);
        assertEquals(400, response.status());
    }

    @Test
    @DisplayName("Exceção 3: deve retornar HTTP 404 quando equipamento não existir ou não for Control iD")
    void testCreateOrModifyObjectsEquipmentNotFound() throws Exception {
        when(equipmentService.findById(999L)).thenReturn(null);

        String json = """
                {
                    "object": "users",
                    "values": [{"name": "Test"}]
                }
                """;

        APIResponse response = post("/equipment/999/create_or_modify_objects.fcgi", json);
        assertEquals(404, response.status());
    }

    @Test
    @DisplayName("Exceção 4: deve retornar HTTP 503 quando a simulação do equipamento estiver parada")
    void testCreateOrModifyObjectsSimulationStopped() throws Exception {
        when(simulationEngineService.isRunning(1L)).thenReturn(false);

        String json = """
                {
                    "object": "users",
                    "values": [{"name": "Test"}]
                }
                """;

        APIResponse response = post("/equipment/1/create_or_modify_objects.fcgi", json);
        assertEquals(503, response.status());
    }
}
