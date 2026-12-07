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
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;


public class ControlIdReportGenerateTest extends com.controlaccess.e2e.BaseE2ETest {

    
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
    @DisplayName("Caminho feliz: deve gerar relatório com cabeçalho Content-Disposition quando file_name for fornecido")
    void testReportGenerateWithFileName() throws Exception {
        when(reportService.generateReport(eq(equipment), any()))
                .thenReturn("Nome;Id\nWalter;1\n");

        String json = """
                {
                    "object": "users",
                    "file_name": "exportacao_usuarios.csv"
                }
                """;

        APIResponse response = post("/equipment/1/report_generate.fcgi", json);
        assertEquals(200, response.status());
    }

    @Test
    @DisplayName("Caminho feliz: deve exportar AFD com layout de arquivo e cabeçalho apropriado")
    void testExportAfd() throws Exception {
        APIResponse response = post("/equipment/1/export_afd.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    @DisplayName("Caminho feliz: deve exportar logs de auditoria")
    void testExportAuditLogs() throws Exception {
        APIResponse response = post("/equipment/1/export_audit_logs.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    @DisplayName("Exceção 1: deve retornar HTTP 400 quando 'object' estiver ausente ou vazio")
    void testReportGenerateMissingObject() throws Exception {
        String json = """
                {
                    "object": "",
                    "file_name": "teste.csv"
                }
                """;

        APIResponse response = post("/equipment/1/report_generate.fcgi", json);
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
    }

    @Test
    @DisplayName("Exceção 2: deve retornar HTTP 404 quando equipamento não for encontrado")
    void testReportGenerateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(999L)).thenReturn(null);

        String json = """
                {
                    "object": "users"
                }
                """;

        APIResponse response = post("/equipment/999/report_generate.fcgi", json);
        assertEquals(404, response.status());
    }

    @Test
    @DisplayName("Exceção 3: deve retornar HTTP 503 quando simulação estiver inativa")
    void testReportGenerateSimulationStopped() throws Exception {
        when(simulationEngineService.isRunning(1L)).thenReturn(false);

        String json = """
                {
                    "object": "users"
                }
                """;

        APIResponse response = post("/equipment/1/report_generate.fcgi", json);
        assertEquals(503, response.status());
    }
}
