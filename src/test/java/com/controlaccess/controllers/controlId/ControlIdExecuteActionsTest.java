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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


public class ControlIdExecuteActionsTest extends com.controlaccess.e2e.BaseE2ETest {

    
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

        when(sessionManager.isValidSession(any(), any())).thenReturn(true);
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
    }

    @Test
    @DisplayName("Deve executar ação 'door' abrindo a porta informada")
    void shouldExecuteDoorAction() throws Exception {
        String json = """
            {
                "actions": [
                    { "action": "door", "parameters": "door=1" }
                ]
            }
            """;

        APIResponse response = post("/equipment/1/execute_actions.fcgi", json);
        assertEquals(200, response.status());

        verify(equipmentStateService).setDoorState(1L, 1, true);
    }

    @Test
    @DisplayName("Deve executar ação 'sec_box' abrindo a porta remota do módulo")
    void shouldExecuteSecBoxAction() throws Exception {
        String json = """
            {
                "actions": [
                    { "action": "sec_box", "parameters": "id=65793, reason=3" }
                ]
            }
            """;

        APIResponse response = post("/equipment/1/execute_actions.fcgi", json);
        assertEquals(200, response.status());

        verify(equipmentStateService).setSecBoxState(1L, 65793L, true);
    }

    @Test
    @DisplayName("Deve executar ação 'catra' liberando sentido de giro da catraca")
    void shouldExecuteCatraDirectionAction() throws Exception {
        String json = """
            {
                "actions": [
                    { "action": "catra", "parameters": "allow=clockwise" }
                ]
            }
            """;

        APIResponse response = post("/equipment/1/execute_actions.fcgi", json);
        assertEquals(200, response.status());

        verify(equipmentStateService).setTurnstileDirection(1L, "clockwise");
    }

    @Test
    @DisplayName("Deve executar ação 'catra' ativando relé informado")
    void shouldExecuteCatraRelayAction() throws Exception {
        String json = """
            {
                "actions": [
                    { "action": "catra", "parameters": "relay=2" }
                ]
            }
            """;

        APIResponse response = post("/equipment/1/execute_actions.fcgi", json);
        assertEquals(200, response.status());

        verify(equipmentStateService).setRelayState(1L, 2, true);
    }

    @Test
    @DisplayName("Deve executar ação 'open_collector' abrindo a urna de cartões")
    void shouldExecuteOpenCollectorAction() throws Exception {
        String json = """
            {
                "actions": [
                    { "action": "open_collector", "parameters": "" }
                ]
            }
            """;

        APIResponse response = post("/equipment/1/execute_actions.fcgi", json);
        assertEquals(200, response.status());

        verify(equipmentStateService).setCollectorOpen(1L, true);
    }

    @Test
    @DisplayName("Deve executar múltiplas ações na mesma requisição")
    void shouldExecuteMultipleActions() throws Exception {
        String json = """
            {
                "actions": [
                    { "action": "door", "parameters": "door=1" },
                    { "action": "catra", "parameters": "allow=both" }
                ]
            }
            """;

        APIResponse response = post("/equipment/1/execute_actions.fcgi", json);
        assertEquals(200, response.status());

        verify(equipmentStateService).setDoorState(1L, 1, true);
        verify(equipmentStateService).setTurnstileDirection(1L, "both");
    }

    @Test
    @DisplayName("Exceção 1: Deve retornar 404 quando o equipamento não existe")
    void shouldReturn404WhenEquipmentNotFound() throws Exception {
        when(equipmentService.findById(99L)).thenReturn(null);

        String json = """
            {
                "actions": [ { "action": "door", "parameters": "door=1" } ]
            }
            """;

        APIResponse response = post("/equipment/99/execute_actions.fcgi", json);
        assertEquals(404, response.status());
    }

    @Test
    @DisplayName("Exceção 2: Deve retornar 503 quando a simulação está desligada")
    void shouldReturn503WhenSimulationStopped() throws Exception {
        when(simulationEngineService.isRunning(1L)).thenReturn(false);

        String json = """
            {
                "actions": [ { "action": "door", "parameters": "door=1" } ]
            }
            """;

        APIResponse response = post("/equipment/1/execute_actions.fcgi", json);
        assertEquals(503, response.status());
    }

    @Test
    @DisplayName("Exceção 3: Deve retornar 400 quando 'actions' estiver vazia ou nula")
    void shouldReturn400WhenActionsEmpty() throws Exception {
        String json = """
            {
                "actions": []
            }
            """;

        APIResponse response = post("/equipment/1/execute_actions.fcgi", json);
        assertEquals(400, response.status());
    }

    @Test
    @DisplayName("Exceção 4: Deve retornar 400 quando ação for desconhecida")
    void shouldReturn400WhenActionUnknown() throws Exception {
        String json = """
            {
                "actions": [
                    { "action": "invalid_action_foo", "parameters": "x=1" }
                ]
            }
            """;

        APIResponse response = post("/equipment/1/execute_actions.fcgi", json);
        assertEquals(400, response.status());
    }
}
