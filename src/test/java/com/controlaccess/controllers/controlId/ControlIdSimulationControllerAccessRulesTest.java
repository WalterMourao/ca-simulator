package com.controlaccess.controllers.controlId;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.controlId.AccessRule;
import com.controlaccess.models.controlId.GroupAccessRule;
import com.controlaccess.repositories.controlId.AccessRuleSchemaRepository;
import com.controlaccess.repositories.controlId.GroupAccessRuleSchemaRepository;
import com.controlaccess.repositories.controlId.GroupSchemaRepository;
import com.controlaccess.repositories.controlId.UserGroupSchemaRepository;
import com.controlaccess.repositories.controlId.UserSchemaRepository;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.EquipmentStateService;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.controlId.ControlIdSessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;


public class ControlIdSimulationControllerAccessRulesTest extends com.controlaccess.e2e.BaseE2ETest {

    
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
    private com.controlaccess.repositories.controlId.TimeZoneSchemaRepository timeZoneSchemaRepository;

    @MockBean
    private com.controlaccess.repositories.controlId.TimeSpanSchemaRepository timeSpanSchemaRepository;

    @MockBean
    private com.controlaccess.repositories.controlId.AccessRuleTimeZoneSchemaRepository accessRuleTimeZoneSchemaRepository;

    @MockBean
    private com.controlaccess.repositories.controlId.ControlIdObjectSchemaRepository objectSchemaRepository;

    @MockBean
    private ControlIdSessionManager sessionManager;

    @MockBean
    private com.controlaccess.services.controlId.ControlIdObjectSyncHelper objectSyncHelper;

    @MockBean
    private com.controlaccess.services.controlId.ControlIdReportService reportService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(10L);
        equipment.setName("Leitor Facial Teste");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);

        when(sessionManager.isValidSession(any(), any())).thenReturn(true);
        when(equipmentService.findById(10L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(10L)).thenReturn(true);
    }

    @Test
    @DisplayName("Caminho Feliz: Criar access_rules e group_access_rules via create_objects.fcgi")
    void testCreateAccessRulesAndGroupAccessRules() throws Exception {
        when(objectSchemaRepository.save(eq(equipment), eq("access_rules"), any())).thenReturn(
            com.controlaccess.models.controlId.ControlIdObjectRecord.builder().id(101L).object("access_rules").content("{\"name\":\"Regra Geral\"}").build()
        );
        when(objectSchemaRepository.save(eq(equipment), eq("group_access_rules"), any())).thenReturn(
            com.controlaccess.models.controlId.ControlIdObjectRecord.builder().id(201L).object("group_access_rules").content("{\"group_id\":5}").build()
        );

        String createRulePayload = "{\"object\":\"access_rules\",\"values\":[{\"name\":\"Regra Geral\",\"type\":0,\"priority\":1}]}";
        APIResponse response = post("/equipment/10/create_objects.fcgi", createRulePayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("101"));

        String createGarPayload = "{\"object\":\"group_access_rules\",\"values\":[{\"group_id\":5,\"access_rule_id\":101}]}";
        APIResponse response2 = post("/equipment/10/create_objects.fcgi", createGarPayload);
        assertEquals(200, response2.status());
        assertTrue(response2.text().contains("201"));

        verify(objectSchemaRepository).save(eq(equipment), eq("access_rules"), any());
        verify(objectSchemaRepository).save(eq(equipment), eq("group_access_rules"), any());
    }

    @Test
    @DisplayName("Caminho Feliz: Carregar access_rules e group_access_rules via load_objects.fcgi")
    void testLoadAccessRulesAndGroupAccessRules() throws Exception {
        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("access_rules"), any())).thenReturn(
            List.of(java.util.Map.of("id", 101L, "name", "Regra Comercial"))
        );
        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("group_access_rules"), any())).thenReturn(
            List.of(java.util.Map.of("id", 201L, "group_id", 5, "access_rule_id", 101L))
        );

        String loadRulesPayload = "{\"object\":\"access_rules\"}";
        APIResponse response = post("/equipment/10/load_objects.fcgi", loadRulesPayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("101"));
        assertTrue(response.text().contains("Regra Comercial"));

        String loadGarPayload = "{\"object\":\"group_access_rules\"}";
        APIResponse response2 = post("/equipment/10/load_objects.fcgi", loadGarPayload);
        assertEquals(200, response2.status());
        assertTrue(response2.text().contains("201"));
        assertTrue(response2.text().contains("5"));
        assertTrue(response2.text().contains("101"));
    }

    @Test
    @DisplayName("Caminho Feliz: Modificar e destruir access_rules e group_access_rules")
    void testModifyAndDestroyObjects() throws Exception {
        when(objectSchemaRepository.updateContent(eq(equipment), eq(101L), eq("access_rules"), any())).thenReturn(1);

        String modifyPayload = "{\"object\":\"access_rules\",\"values\":[{\"id\":101,\"name\":\"Regra Modificada\"}]}";
        APIResponse response = post("/equipment/10/modify_objects.fcgi", modifyPayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("1"));

        when(objectSchemaRepository.deleteByObjectAndFilter(eq(equipment), eq("access_rules"), any())).thenReturn(1);
        String destroyRulePayload = "{\"object\":\"access_rules\",\"where\":{\"access_rules\":{\"id\":101}}}";
        APIResponse response2 = post("/equipment/10/destroy_objects.fcgi", destroyRulePayload);
        assertEquals(200, response2.status());
        assertTrue(response2.text().contains("1"));
        verify(objectSchemaRepository).deleteByObjectAndFilter(eq(equipment), eq("access_rules"), any());

        when(objectSchemaRepository.deleteByObjectAndFilter(eq(equipment), eq("group_access_rules"), any())).thenReturn(1);
        String destroyGarPayload = "{\"object\":\"group_access_rules\",\"where\":{\"group_access_rules\":{\"group_id\":5,\"access_rule_id\":101}}}";
        APIResponse response3 = post("/equipment/10/destroy_objects.fcgi", destroyGarPayload);
        assertEquals(200, response3.status());
        assertTrue(response3.text().contains("1"));
        verify(objectSchemaRepository).deleteByObjectAndFilter(eq(equipment), eq("group_access_rules"), any());
    }

    @Test
    @DisplayName("Exceção 1: Retorna 503 SERVICE_UNAVAILABLE quando equipamento não está em simulação")
    void testSimulationNotRunningReturns503() throws Exception {
        when(simulationEngineService.isRunning(10L)).thenReturn(false);

        String payload = "{\"object\":\"access_rules\"}";
        APIResponse response = post("/equipment/10/load_objects.fcgi", payload);
        assertEquals(503, response.status());
    }

    @Test
    @DisplayName("Exceção 2: Retorna 404 NOT_FOUND para equipamento inexistente")
    void testEquipmentNotFoundReturns404() throws Exception {
        when(equipmentService.findById(999L)).thenReturn(null);

        String payload = "{\"object\":\"access_rules\"}";
        APIResponse response = post("/equipment/999/load_objects.fcgi", payload);
        assertEquals(404, response.status());
    }

    @Test
    @DisplayName("Exceção 3: Retorna 400 BAD_REQUEST para body inválido ou malformado")
    void testMalformedPayloadReturns400() throws Exception {
        APIResponse response = post("/equipment/10/create_objects.fcgi", "invalid-json");
        assertEquals(400, response.status());
    }
}
