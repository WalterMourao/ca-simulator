package com.controlaccess.controllers.controlId;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentState;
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
import static org.mockito.Mockito.when;


public class ControlIdDoorStateTest extends com.controlaccess.e2e.BaseE2ETest {

    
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
    private EquipmentState equipmentState;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(1L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);

        equipmentState = new EquipmentState(1L);

        when(sessionManager.isValidSession(any(), any())).thenReturn(true);
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        when(equipmentStateService.getState(1L)).thenReturn(equipmentState);
    }

    @Test
    @DisplayName("Deve retornar portas fechadas (open = false) por padrão em door_state.fcgi")
    void shouldReturnDefaultClosedDoorsInDoorState() throws Exception {
        APIResponse response = post("/equipment/1/door_state.fcgi", "{}");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("1"));
        assertTrue(response.text().contains("false"));
        assertTrue(response.text().contains("2"));
        assertTrue(response.text().contains("false"));
    }

    @Test
    @DisplayName("Deve retornar portas fechadas (open = false) por padrão em doors_state.fcgi")
    void shouldReturnDefaultClosedDoorsInDoorsState() throws Exception {
        APIResponse response = post("/equipment/1/doors_state.fcgi", "{}");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("1"));
        assertTrue(response.text().contains("false"));
    }

    @Test
    @DisplayName("Deve refletir estado aberto de porta quando comutado no EquipmentStateService")
    void shouldReflectOpenDoorState() throws Exception {
        equipmentState.setDoorState(1, true);

        APIResponse response = post("/equipment/1/door_state.fcgi", "{}");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("1"));
        assertTrue(response.text().contains("true"));
        assertTrue(response.text().contains("2"));
        assertTrue(response.text().contains("false"));
    }

    @Test
    @DisplayName("Deve incluir sec_boxes na resposta quando existirem módulos conectados")
    void shouldIncludeSecBoxesWhenPresent() throws Exception {
        equipmentState.setSecBoxState(65793L, true);

        APIResponse response = post("/equipment/1/door_state.fcgi", "{}");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("65793"));
        assertTrue(response.text().contains("true"));
    }

    @Test
    @DisplayName("Deve suportar requisições GET para consulta de estado")
    void shouldSupportGetRequestForDoorState() throws Exception {
        APIResponse response = get("/equipment/1/door_state.fcgi");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("false"));
    }

    @Test
    @DisplayName("Exceção 1: Deve retornar 404 quando o equipamento não existe")
    void shouldReturn404WhenEquipmentNotFound() throws Exception {
        when(equipmentService.findById(99L)).thenReturn(null);

        APIResponse response = post("/equipment/99/door_state.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    @DisplayName("Exceção 2: Deve retornar 503 quando a simulação está desligada")
    void shouldReturn503WhenSimulationStopped() throws Exception {
        when(simulationEngineService.isRunning(1L)).thenReturn(false);

        APIResponse response = post("/equipment/1/door_state.fcgi", null);
        assertEquals(503, response.status());
    }
}
