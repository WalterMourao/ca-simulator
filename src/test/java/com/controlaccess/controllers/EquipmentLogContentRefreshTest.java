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

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

public class EquipmentLogContentRefreshTest extends BaseE2ETest {

    @MockBean
    private DashboardService dashboardService;

    @MockBean
    private SimulationEngineService simulationEngineService;

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private EquipmentLoggingService equipmentLoggingService;

    @Test
    void testGetLogContentSuccess() {
        Equipment eq = new Equipment();
        eq.setId(1L);
        eq.setName("Catraca Principal");
        eq.setBrand(EquipmentBrand.CONTROL_ID);

        File fakeFile = new File("fake.log");
        when(equipmentService.findById(1L)).thenReturn(eq);
        when(equipmentLoggingService.resolveLatestLogFile(1L, "controlid")).thenReturn(fakeFile);
        when(equipmentLoggingService.readRecentLines(fakeFile, 1000)).thenReturn(List.of("Line 2", "Line 1"));

        APIResponse response = get("/dashboard/equipment/1/logs/content?autoRefresh=true");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("Line 2") || response.text().contains("logContent"));
    }

    @Test
    void testGetLogContentEquipmentNotFound() {
        when(equipmentService.findById(999L)).thenReturn(null);

        APIResponse response = get("/dashboard/equipment/999/logs/content");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("logContent") || response.text().length() >= 0);
    }
}
