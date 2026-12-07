package com.controlaccess.interceptors;

import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.controlId.ControlIdSessionManager;
import com.microsoft.playwright.APIResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ControlIdSessionInterceptorTest extends BaseE2ETest {

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private SimulationEngineService simulationEngineService;

    @Autowired
    private ControlIdSessionManager sessionManager;

    private String validSession;

    @BeforeEach
    void setUp() {
        sessionManager.clearAllSessions();

        Equipment equipment = new Equipment();
        equipment.setId(1L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        Mockito.when(equipmentService.findById(1L)).thenReturn(equipment);
        Mockito.when(simulationEngineService.isRunning(1L)).thenReturn(true);
        
        validSession = sessionManager.createSession(1L);
    }

    @Test
    void testProtectedEndpointWithValidSession() {
        APIResponse response = get("/equipment/1/system/info.fcgi?session=" + validSession);
        assertEquals(200, response.status());
    }

    @Test
    void testProtectedEndpointMissingSession() {
        APIResponse response = get("/equipment/1/system/info.fcgi");
        assertEquals(401, response.status());
    }

    @Test
    void testProtectedEndpointInvalidSession() {
        APIResponse response = get("/equipment/1/system/info.fcgi?session=invalid-session-id");
        assertEquals(401, response.status());
    }

    @Test
    void testProtectedEndpointWrongEquipmentSession() {
        Equipment equipment2 = new Equipment();
        equipment2.setId(2L);
        equipment2.setBrand(EquipmentBrand.CONTROL_ID);
        Mockito.when(equipmentService.findById(2L)).thenReturn(equipment2);
        Mockito.when(simulationEngineService.isRunning(2L)).thenReturn(true);
        
        String session2 = sessionManager.createSession(2L);

        APIResponse response = get("/equipment/1/system/info.fcgi?session=" + session2);
        assertEquals(401, response.status());
    }
}
