package com.controlaccess.controllers.controlId;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.controlId.AccessRuleTimeZone;
import com.controlaccess.models.controlId.TimeSpan;
import com.controlaccess.models.controlId.TimeZone;
import com.controlaccess.repositories.controlId.*;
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


public class ControlIdSimulationControllerTimeZonesTest extends com.controlaccess.e2e.BaseE2ETest {

    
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

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(10L);
        equipment.setName("Control iD Teste Horários");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);

        when(sessionManager.isValidSession(any(), any())).thenReturn(true);
        when(equipmentService.findById(10L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(10L)).thenReturn(true);
    }

    @Test
    @DisplayName("Caminho Feliz: Criar time_zones, time_spans e access_rule_time_zones via create_objects.fcgi")
    void testCreateObjectsHappyPath() throws Exception {
        when(objectSchemaRepository.save(eq(equipment), eq("time_zones"), any())).thenReturn(
            com.controlaccess.models.controlId.ControlIdObjectRecord.builder().id(11L).object("time_zones").content("{\"name\":\"Comercial\"}").build()
        );
        when(objectSchemaRepository.save(eq(equipment), eq("time_spans"), any())).thenReturn(
            com.controlaccess.models.controlId.ControlIdObjectRecord.builder().id(22L).object("time_spans").content("{\"start\":28800}").build()
        );
        when(objectSchemaRepository.save(eq(equipment), eq("access_rule_time_zones"), any())).thenReturn(
            com.controlaccess.models.controlId.ControlIdObjectRecord.builder().id(33L).object("access_rule_time_zones").content("{\"access_rule_id\":1}").build()
        );

        // create time_zones
        APIResponse response = post("/equipment/10/create_objects.fcgi", "{\"object\":\"time_zones\",\"values\":[{\"name\":\"Comercial\"}]}");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("11"));

        // create time_spans
        APIResponse response2 = post("/equipment/10/create_objects.fcgi", "{\"object\":\"time_spans\",\"values\":[{\"time_zone_id\":11,\"start\":28800,\"end\":64800,\"mon\":1}]}");
        assertEquals(200, response2.status());
        assertTrue(response2.text().contains("22"));

        // create access_rule_time_zones
        APIResponse response3 = post("/equipment/10/create_objects.fcgi", "{\"object\":\"access_rule_time_zones\",\"values\":[{\"access_rule_id\":1,\"time_zone_id\":11}]}");
        assertEquals(200, response3.status());
        assertTrue(response3.text().contains("33"));

        verify(objectSchemaRepository).save(eq(equipment), eq("time_zones"), any());
        verify(objectSchemaRepository).save(eq(equipment), eq("time_spans"), any());
        verify(objectSchemaRepository).save(eq(equipment), eq("access_rule_time_zones"), any());
    }

    @Test
    @DisplayName("Caminho Feliz: Carregar time_zones e time_spans via load_objects.fcgi")
    void testLoadObjectsHappyPath() throws Exception {
        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("time_zones"), any()))
                .thenReturn(List.of(java.util.Map.of("id", 11L, "name", "Comercial")));

        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("time_spans"), any()))
                .thenReturn(List.of(java.util.Map.of("id", 22L, "time_zone_id", 11, "start", 28800, "end", 64800, "sun", 0, "mon", 1)));

        APIResponse response = post("/equipment/10/load_objects.fcgi", "{\"object\":\"time_zones\"}");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("11"));
        assertTrue(response.text().contains("Comercial"));

        APIResponse response2 = post("/equipment/10/load_objects.fcgi", "{\"object\":\"time_spans\"}");
        assertEquals(200, response2.status());
        assertTrue(response2.text().contains("22"));
        assertTrue(response2.text().contains("28800"));
        assertTrue(response2.text().contains("64800"));
    }

    @Test
    @DisplayName("Caminho Feliz: Modificar e Destruir time_zones via modify_objects.fcgi e destroy_objects.fcgi")
    void testModifyAndDestroyObjectsHappyPath() throws Exception {
        when(objectSchemaRepository.updateContent(eq(equipment), eq(11L), eq("time_zones"), any())).thenReturn(1);

        APIResponse response = post("/equipment/10/modify_objects.fcgi", "{\"object\":\"time_zones\",\"values\":[{\"id\":11,\"name\":\"Comercial Novo\"}]}");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("1"));

        when(objectSchemaRepository.deleteByObjectAndFilter(eq(equipment), eq("time_zones"), any())).thenReturn(1);
        APIResponse response2 = post("/equipment/10/destroy_objects.fcgi", "{\"object\":\"time_zones\",\"where\":{\"time_zones\":{\"id\":11}}}");
        assertEquals(200, response2.status());
        assertTrue(response2.text().contains("1"));

        verify(objectSchemaRepository, times(1)).deleteByObjectAndFilter(eq(equipment), eq("time_zones"), any());
    }

    @Test
    @DisplayName("Exceção 1: Rejeitar payload sem valores obrigatórios na criação")
    void testExceptionPayloadInvalido() throws Exception {
        APIResponse response = post("/equipment/10/create_objects.fcgi", "{\"object\":\"time_zones\",\"values\":[]}");
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
    }

    @Test
    @DisplayName("Exceção 2: Rejeitar requisição quando o equipamento não estiver em simulação")
    void testExceptionEquipamentoNaoEmSimulacao() throws Exception {
        when(simulationEngineService.isRunning(10L)).thenReturn(false);

        APIResponse response = post("/equipment/10/load_objects.fcgi", "{\"object\":\"time_zones\"}");
        assertEquals(503, response.status());
    }

    @Test
    @DisplayName("Exceção 3: Equipamento de outra marca ou inexistente")
    void testExceptionEquipamentoInexistente() throws Exception {
        when(equipmentService.findById(999L)).thenReturn(null);

        APIResponse response = post("/equipment/999/create_objects.fcgi", "{\"object\":\"time_zones\",\"values\":[{\"name\":\"Comercial\"}]}");
        assertEquals(404, response.status());
    }
}
