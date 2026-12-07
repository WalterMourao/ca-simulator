package com.controlaccess.services;

import com.controlaccess.models.Equipment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.net.ServerSocket;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class SimulationEngineServiceTest {

    private SettingsService settingsService;
    private EquipmentService equipmentService;
    private EquipmentLoggingService equipmentLoggingService;
    private SimulationEngineService simulationEngineService;

    @BeforeEach
    void setUp() {
        settingsService = mock(SettingsService.class);
        equipmentService = mock(EquipmentService.class);
        equipmentLoggingService = mock(EquipmentLoggingService.class);
        simulationEngineService = new SimulationEngineService(settingsService, equipmentService, equipmentLoggingService);
    }



    private int getFreePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            return 30000 + (int)(Math.random() * 10000);
        }
    }

    @Test
    void testStartSimulationSuccess() {
        when(settingsService.getMaxThreads()).thenReturn(2);
        Equipment eq = new Equipment();
        eq.setId(1L);
        eq.setPort(getFreePort());
        when(equipmentService.findById(1L)).thenReturn(eq);

        boolean result = simulationEngineService.startSimulation(1L);
        assertTrue(result);
        assertTrue(simulationEngineService.isRunning(1L));
    }

    @Test
    void testStartSimulationExceedsLimit() {
        when(settingsService.getMaxThreads()).thenReturn(1);
        Equipment eq1 = new Equipment(); eq1.setId(1L); eq1.setPort(getFreePort());
        Equipment eq2 = new Equipment(); eq2.setId(2L); eq2.setPort(getFreePort());
        when(equipmentService.findById(1L)).thenReturn(eq1);
        when(equipmentService.findById(2L)).thenReturn(eq2);

        assertTrue(simulationEngineService.startSimulation(1L));
        assertFalse(simulationEngineService.startSimulation(2L)); // Should fail because limit is 1
        
        assertTrue(simulationEngineService.isRunning(1L));
        assertFalse(simulationEngineService.isRunning(2L));
    }

    @Test
    void testStopSimulation() {
        when(settingsService.getMaxThreads()).thenReturn(2);
        Equipment eq = new Equipment();
        eq.setId(1L);
        eq.setPort(getFreePort());
        when(equipmentService.findById(1L)).thenReturn(eq);

        simulationEngineService.startSimulation(1L);
        assertTrue(simulationEngineService.isRunning(1L));

        simulationEngineService.stopSimulation(1L);
        assertFalse(simulationEngineService.isRunning(1L));
    }
}
