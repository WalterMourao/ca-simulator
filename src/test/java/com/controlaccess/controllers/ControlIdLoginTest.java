package com.controlaccess.controllers;

import com.controlaccess.dto.controlid.ControlIdLoginRequestDTO;
import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.controlId.ControlIdSessionManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ControlIdLoginTest extends BaseE2ETest {

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private SimulationEngineService simulationEngineService;

    @Autowired
    private ControlIdSessionManager sessionManager;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        sessionManager.clearAllSessions();

        Equipment equipment = new Equipment();
        equipment.setId(1L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);

        Mockito.when(equipmentService.findById(1L)).thenReturn(equipment);
        Mockito.when(simulationEngineService.isRunning(1L)).thenReturn(true);
        
        // Setup equipment 2 (Not running)
        Equipment equipment2 = new Equipment();
        equipment2.setId(2L);
        equipment2.setBrand(EquipmentBrand.CONTROL_ID);
        Mockito.when(equipmentService.findById(2L)).thenReturn(equipment2);
        Mockito.when(simulationEngineService.isRunning(2L)).thenReturn(false);
    }

    @Test
    void testLoginHappyPath() throws Exception {
        ControlIdLoginRequestDTO request = ControlIdLoginRequestDTO.builder()
                .login("admin")
                .password("admin")
                .build();

        APIResponse response = post("/equipment/1/login.fcgi", objectMapper.writeValueAsString(request));
        assertEquals(200, response.status());
        assertTrue(response.text().contains("session"));
    }

    @Test
    void testLoginWithCustomConfiguredCredentials_Success() throws Exception {
        Equipment customEquipment = new Equipment();
        customEquipment.setId(3L);
        customEquipment.setBrand(EquipmentBrand.CONTROL_ID);
        customEquipment.setConfiguration("{\"login\":\"user123\",\"password\":\"pass456\"}");

        Mockito.when(equipmentService.findById(3L)).thenReturn(customEquipment);
        Mockito.when(simulationEngineService.isRunning(3L)).thenReturn(true);

        ControlIdLoginRequestDTO request = ControlIdLoginRequestDTO.builder()
                .login("user123")
                .password("pass456")
                .build();

        APIResponse response = post("/equipment/3/login.fcgi", objectMapper.writeValueAsString(request));
        assertEquals(200, response.status());
        assertTrue(response.text().contains("session"));
    }

    @Test
    void testLoginWithCustomConfiguredCredentials_WrongPassword() throws Exception {
        Equipment customEquipment = new Equipment();
        customEquipment.setId(3L);
        customEquipment.setBrand(EquipmentBrand.CONTROL_ID);
        customEquipment.setConfiguration("{\"login\":\"user123\",\"password\":\"pass456\"}");

        Mockito.when(equipmentService.findById(3L)).thenReturn(customEquipment);
        Mockito.when(simulationEngineService.isRunning(3L)).thenReturn(true);

        ControlIdLoginRequestDTO request = ControlIdLoginRequestDTO.builder()
                .login("user123")
                .password("wrongpassword")
                .build();

        APIResponse response = post("/equipment/3/login.fcgi", objectMapper.writeValueAsString(request));
        assertEquals(401, response.status());
    }

    @Test
    void testLoginWithCustomConfiguredCredentials_WrongUser() throws Exception {
        Equipment customEquipment = new Equipment();
        customEquipment.setId(3L);
        customEquipment.setBrand(EquipmentBrand.CONTROL_ID);
        customEquipment.setConfiguration("{\"login\":\"user123\",\"password\":\"pass456\"}");

        Mockito.when(equipmentService.findById(3L)).thenReturn(customEquipment);
        Mockito.when(simulationEngineService.isRunning(3L)).thenReturn(true);

        ControlIdLoginRequestDTO request = ControlIdLoginRequestDTO.builder()
                .login("otheruser")
                .password("pass456")
                .build();

        APIResponse response = post("/equipment/3/login.fcgi", objectMapper.writeValueAsString(request));
        assertEquals(401, response.status());
    }

    @Test
    void testLoginInvalidCredentials() throws Exception {
        ControlIdLoginRequestDTO request = ControlIdLoginRequestDTO.builder()
                .login("admin")
                .password("wrongpassword")
                .build();

        APIResponse response = post("/equipment/1/login.fcgi", objectMapper.writeValueAsString(request));
        assertEquals(401, response.status());
    }

    @Test
    void testLoginEquipmentNotRunning() throws Exception {
        ControlIdLoginRequestDTO request = ControlIdLoginRequestDTO.builder()
                .login("admin")
                .password("admin")
                .build();

        APIResponse response = post("/equipment/2/login.fcgi", objectMapper.writeValueAsString(request));
        assertEquals(503, response.status());
    }

    @Test
    void testLoginEquipmentNotFound() throws Exception {
        ControlIdLoginRequestDTO request = ControlIdLoginRequestDTO.builder()
                .login("admin")
                .password("admin")
                .build();

        APIResponse response = post("/equipment/999/login.fcgi", objectMapper.writeValueAsString(request));
        assertEquals(404, response.status());
    }
    
    @Test
    void testLogoutHappyPath() {
        String session = sessionManager.createSession(1L);

        APIResponse response = post("/equipment/1/logout.fcgi?session=" + session, null);
        assertEquals(200, response.status());
    }

    @Test
    void testLogoutInvalidSession() {
        APIResponse response = post("/equipment/1/logout.fcgi?session=invalid-session-uuid", null);
        assertEquals(401, response.status());
    }
}
