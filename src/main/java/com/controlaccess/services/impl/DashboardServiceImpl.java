package com.controlaccess.services.impl;

import com.controlaccess.dto.AccessLogSummaryDTO;
import com.controlaccess.dto.DashboardSummaryDTO;
import com.controlaccess.dto.EquipmentSimulationStatusDTO;
import com.controlaccess.models.AccessLog;
import com.controlaccess.models.Equipment;
import com.controlaccess.services.AccessLogService;
import com.controlaccess.services.DashboardService;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.SimulationEngineService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class DashboardServiceImpl implements DashboardService {
    
    private final EquipmentService equipmentService;
    private final AccessLogService accessLogService;
    private final SimulationEngineService simulationEngineService;

    public DashboardServiceImpl(EquipmentService equipmentService, AccessLogService accessLogService, SimulationEngineService simulationEngineService) {
        this.equipmentService = equipmentService;
        this.accessLogService = accessLogService;
        this.simulationEngineService = simulationEngineService;
    }

    @Override
    public DashboardSummaryDTO getDashboardSummary() {
        List<Equipment> allActive = equipmentService.findAllActive();
        int total = allActive.size();
        
        List<AccessLog> recent = accessLogService.getRecentLogs();
        List<AccessLogSummaryDTO> logs = recent.stream().map(l -> 
            new AccessLogSummaryDTO(l.getTimestamp(), l.getEquipment().getName(), l.getPersonName(), l.getStatus())
        ).collect(Collectors.toList());
        
        List<EquipmentSimulationStatusDTO> statuses = allActive.stream().map(e ->
            new EquipmentSimulationStatusDTO(e.getId(), e.getName(), 
                e.getBrand() != null ? e.getBrand().getDescription() : "", 
                e.getType() != null ? e.getType().getDescription() : "", 
                simulationEngineService.isRunning(e.getId()))
        ).collect(Collectors.toList());
        
        long online = statuses.stream().filter(EquipmentSimulationStatusDTO::isRunning).count();

        return new DashboardSummaryDTO(total, (int) online, total - (int) online, logs, statuses);
    }
}
