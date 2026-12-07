package com.controlaccess.services;

import com.controlaccess.models.Equipment;
import com.controlaccess.proxy.EquipmentProxyServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SimulationEngineService {

    private static final Logger logger = LoggerFactory.getLogger(SimulationEngineService.class);

    @Value("${server.port:8080}")
    private int serverPort;

    private final SettingsService settingsService;
    private final EquipmentService equipmentService;
    private final EquipmentLoggingService equipmentLoggingService;
    private final Map<Long, EquipmentProxyServer> activeProxies = new ConcurrentHashMap<>();

    public SimulationEngineService(SettingsService settingsService, EquipmentService equipmentService, EquipmentLoggingService equipmentLoggingService) {
        this.settingsService = settingsService;
        this.equipmentService = equipmentService;
        this.equipmentLoggingService = equipmentLoggingService;
    }

    @Autowired
    private ApplicationContext applicationContext;

    private int getActualServerPort() {
        if (applicationContext instanceof org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext) {
            return ((org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext) applicationContext).getWebServer().getPort();
        }
        return serverPort;
    }

    public synchronized boolean startSimulation(Long equipmentId) {

        if (activeProxies.containsKey(equipmentId)) {
            return true; // already running
        }

        int maxThreads = settingsService.getMaxThreads();
        if (activeProxies.size() >= maxThreads) {
            return false; // Limit exceeded
        }

        Equipment equipment = equipmentService.findById(equipmentId);

        try {
            EquipmentProxyServer proxy = new EquipmentProxyServer(equipmentId, equipment.getPort(), getActualServerPort());
            proxy.start();
            activeProxies.put(equipmentId, proxy);
        } catch (Exception e) {
            logger.error("Failed to start proxy for equipment {} on port {}", equipmentId, equipment.getPort(), e);
            return false;
        }

        // Start dedicated logging session for this equipment
        equipmentLoggingService.startSession(equipmentId, equipment.getBrand());

        return true;
    }

    public synchronized void stopSimulation(Long equipmentId) {
        // Stop dedicated logging session for this equipment
        equipmentLoggingService.stopSession(equipmentId);

        EquipmentProxyServer proxy = activeProxies.remove(equipmentId);
        if (proxy != null) {
            proxy.stop();
        }
    }

    public synchronized boolean isRunning(Long equipmentId) {
        return activeProxies.containsKey(equipmentId);
    }
}
