package com.controlaccess.controllers;

import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.services.DashboardService;
import com.controlaccess.services.EquipmentLoggingService;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.SimulationEngineService;
import com.microsoft.playwright.APIResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

public class EquipmentLogViewControllerTest extends BaseE2ETest {

    @MockBean
    private DashboardService dashboardService;

    @MockBean
    private SimulationEngineService simulationEngineService;

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private EquipmentLoggingService equipmentLoggingService;

    @Test
    void testGetEquipmentLogsSuccess() {
        Equipment eq = new Equipment();
        eq.setId(1L);
        eq.setName("Catraca Principal");
        eq.setBrand(EquipmentBrand.CONTROL_ID);

        when(equipmentService.findById(1L)).thenReturn(eq);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);

        APIResponse response = get("/dashboard/equipment/1/logs");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("logModal") || response.text().contains("Catraca Principal") || response.text().contains("modal"));
    }

    // Exception Scenario 1: Equipment not found returns error message in simulationList fragment
    @Test
    void testExceptionScenario1_EquipmentNotFound() {
        when(equipmentService.findById(999L)).thenReturn(null);
        com.controlaccess.dto.DashboardSummaryDTO dummySummary = new com.controlaccess.dto.DashboardSummaryDTO();
        dummySummary.setSimulationStatuses(java.util.Collections.emptyList());
        when(dashboardService.getDashboardSummary()).thenReturn(dummySummary);

        APIResponse response = get("/dashboard/equipment/999/logs");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("Equipamento com ID 999 não encontrado."));
    }

    // Exception Scenario 2: Non-numeric ID in path parameter returns 400 Bad Request
    @Test
    void testExceptionScenario2_NonNumericEquipmentId() {
        APIResponse response = get("/dashboard/equipment/invalid-id/logs");
        assertEquals(400, response.status());
    }

    // Exception Scenario 3: Equipment with empty or no log lines displays properly without failing
    @Test
    void testExceptionScenario3_EquipmentWithoutLogs() {
        Equipment eq = new Equipment();
        eq.setId(2L);
        eq.setName("Facial Hikvision");
        eq.setBrand(EquipmentBrand.HIKVISION);

        when(equipmentService.findById(2L)).thenReturn(eq);
        when(equipmentLoggingService.resolveLatestLogFile(2L, "hikvision")).thenReturn(null);

        APIResponse response = get("/dashboard/equipment/2/logs");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("logModal") || response.text().contains("Facial Hikvision") || response.text().contains("modal"));
    }
}
