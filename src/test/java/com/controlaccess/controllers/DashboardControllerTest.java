package com.controlaccess.controllers;

import com.controlaccess.dto.DashboardSummaryDTO;
import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.services.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

public class DashboardControllerTest extends BaseE2ETest {

    @MockBean
    private DashboardService dashboardService;

    @Test
    void testGetDashboard() {
        DashboardSummaryDTO mockSummary = new DashboardSummaryDTO(10, 5, 5, new ArrayList<>(), new ArrayList<>());
        when(dashboardService.getDashboardSummary()).thenReturn(mockSummary);

        page.navigate(getBaseUrl() + "/");
        assertTrue(page.content().contains("Dashboard") || page.title().contains("Dashboard"));
    }
}
