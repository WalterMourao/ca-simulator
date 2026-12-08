package com.controlaccess.controllers;

import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.models.AccessLog;
import com.controlaccess.models.Equipment;
import com.controlaccess.services.AccessLogService;
import com.controlaccess.services.EquipmentService;
import com.microsoft.playwright.APIResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

public class AccessLogControllerTest extends BaseE2ETest {

    @MockBean
    private AccessLogService accessLogService;

    @MockBean
    private EquipmentService equipmentService;

    @Test
    void testGetLogsPageWithData() {
        Equipment eq = new Equipment();
        eq.setId(1L);
        eq.setName("Catraca Entrada");

        AccessLog grantedLog = new AccessLog(1L, LocalDateTime.of(2026, 12, 8, 9, 30, 0), eq, "João Silva", "Granted");
        AccessLog deniedLog = new AccessLog(2L, LocalDateTime.of(2026, 12, 8, 9, 25, 0), eq, "Maria Souza", "Denied");

        when(accessLogService.getAllLogs()).thenReturn(List.of(grantedLog, deniedLog));
        when(equipmentService.findAllActive()).thenReturn(List.of(eq));

        APIResponse response = get("/logs");
        assertEquals(200, response.status());
        String body = response.text();
        assertTrue(body.contains("Logs de Acesso"));
        assertTrue(body.contains("Catraca Entrada"));
        assertTrue(body.contains("João Silva"));
        assertTrue(body.contains("Concedido"));
        assertTrue(body.contains("Maria Souza"));
        assertTrue(body.contains("Negado"));
    }

    @Test
    void testGetLogsPageFilteredByEquipment() {
        Equipment eq = new Equipment();
        eq.setId(2L);
        eq.setName("Facial Portaria");

        AccessLog log = new AccessLog(3L, LocalDateTime.of(2026, 12, 8, 9, 35, 0), eq, "Carlos Lima", "OPEN");

        when(accessLogService.getLogsByEquipmentId(2L)).thenReturn(List.of(log));
        when(equipmentService.findAllActive()).thenReturn(List.of(eq));

        APIResponse response = get("/logs?equipmentId=2");
        assertEquals(200, response.status());
        String body = response.text();
        assertTrue(body.contains("Facial Portaria"));
        assertTrue(body.contains("Carlos Lima"));
        assertTrue(body.contains("OPEN"));
    }

    @Test
    void testGetLogsPageEmpty() {
        when(accessLogService.getAllLogs()).thenReturn(Collections.emptyList());
        when(equipmentService.findAllActive()).thenReturn(Collections.emptyList());

        page.navigate(getBaseUrl() + "/logs");
        String content = page.content();
        assertTrue(content.contains("Logs de Acesso"));
        assertTrue(content.contains("Nenhum log de acesso registrado."));
    }
}
