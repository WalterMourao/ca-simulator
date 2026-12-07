package com.controlaccess.controllers;

import com.controlaccess.dto.DashboardSummaryDTO;
import com.controlaccess.models.Equipment;
import com.controlaccess.services.DashboardService;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.SimulationEngineService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/")
public class DashboardController {

    private final DashboardService dashboardService;
    private final SimulationEngineService simulationEngineService;
    private final EquipmentService equipmentService;
    private final com.controlaccess.services.EquipmentLoggingService equipmentLoggingService;

    public DashboardController(DashboardService dashboardService, SimulationEngineService simulationEngineService, EquipmentService equipmentService, com.controlaccess.services.EquipmentLoggingService equipmentLoggingService) {
        this.dashboardService = dashboardService;
        this.simulationEngineService = simulationEngineService;
        this.equipmentService = equipmentService;
        this.equipmentLoggingService = equipmentLoggingService;
    }

    @GetMapping
    public String index(Model model) {
        DashboardSummaryDTO summary = dashboardService.getDashboardSummary();
        model.addAttribute("summary", summary);
        return "dashboard";
    }
    
    @PostMapping("/dashboard/start/{id}")
    public String startSimulation(@PathVariable Long id, Model model) {
        boolean started = simulationEngineService.startSimulation(id);
        if (!started) {
            model.addAttribute("errorMessage", "Número de threads insuficiente. Pause um equipamento ou aumente o limite.");
        }
        model.addAttribute("summary", dashboardService.getDashboardSummary());
        return "fragments/dashboard_simulation_list :: simulationList";
    }

    @PostMapping("/dashboard/stop/{id}")
    public String stopSimulation(@PathVariable Long id, Model model) {
        simulationEngineService.stopSimulation(id);
        model.addAttribute("summary", dashboardService.getDashboardSummary());
        return "fragments/dashboard_simulation_list :: simulationList";
    }

    @PostMapping("/dashboard/start-all")
    public String startAll(Model model) {
        int failed = 0;
        for (Equipment e : equipmentService.findAllActive()) {
            if (!simulationEngineService.startSimulation(e.getId())) {
                failed++;
            }
        }
        if (failed > 0) {
            model.addAttribute("errorMessage", failed + " equipamento(s) não iniciaram devido ao limite de threads.");
        }
        model.addAttribute("summary", dashboardService.getDashboardSummary());
        return "fragments/dashboard_simulation_list :: simulationList";
    }

    @PostMapping("/dashboard/stop-all")
    public String stopAll(Model model) {
        for (Equipment e : equipmentService.findAllActive()) {
            simulationEngineService.stopSimulation(e.getId());
        }
        model.addAttribute("summary", dashboardService.getDashboardSummary());
        return "fragments/dashboard_simulation_list :: simulationList";
    }

    @GetMapping("/dashboard/equipment/{id}/logs")
    public String getEquipmentLogs(@PathVariable Long id, Model model) {
        Equipment equipment = equipmentService.findById(id);
        if (equipment == null) {
            model.addAttribute("errorMessage", "Equipamento com ID " + id + " não encontrado.");
            model.addAttribute("summary", dashboardService.getDashboardSummary());
            return "fragments/dashboard_simulation_list :: simulationList";
        }

        com.controlaccess.dto.EquipmentLogViewDTO logView = buildEquipmentLogViewDTO(equipment, true);
        model.addAttribute("logView", logView);
        return "fragments/equipment_log_modal :: logModal";
    }

    @GetMapping("/dashboard/equipment/{id}/logs/content")
    public String getEquipmentLogContent(@PathVariable Long id,
                                         @org.springframework.web.bind.annotation.RequestParam(defaultValue = "true") boolean autoRefresh,
                                         Model model) {
        Equipment equipment = equipmentService.findById(id);
        if (equipment == null) {
            model.addAttribute("logView", com.controlaccess.dto.EquipmentLogViewDTO.builder()
                    .equipmentId(id)
                    .logLines(java.util.Collections.singletonList("[ERRO: Equipamento não encontrado]"))
                    .build());
            return "fragments/equipment_log_modal :: logContent";
        }

        com.controlaccess.dto.EquipmentLogViewDTO logView = buildEquipmentLogViewDTO(equipment, autoRefresh);
        model.addAttribute("logView", logView);
        return "fragments/equipment_log_modal :: logContent";
    }

    private com.controlaccess.dto.EquipmentLogViewDTO buildEquipmentLogViewDTO(Equipment equipment, boolean autoRefresh) {
        String brandStr = equipment.getBrand() != null ? equipment.getBrand().name().toLowerCase().replace("_", "") : "unknown";
        java.io.File logFile = equipmentLoggingService.resolveLatestLogFile(equipment.getId(), brandStr);
        java.util.List<String> lines = logFile != null ? equipmentLoggingService.readRecentLines(logFile, 1000) : java.util.Collections.emptyList();

        com.controlaccess.models.EquipmentLogSession session = equipmentLoggingService.getActiveSession(equipment.getId());
        String activeFileName = session != null ? session.getLogFileName() + ".log" : (logFile != null ? logFile.getName() : null);

        return com.controlaccess.dto.EquipmentLogViewDTO.builder()
                .equipmentId(equipment.getId())
                .equipmentName(equipment.getName())
                .brand(brandStr)
                .simulationRunning(simulationEngineService.isRunning(equipment.getId()))
                .logLines(lines)
                .totalLinesCount(lines.size())
                .logFileName(activeFileName)
                .autoRefreshEnabled(autoRefresh)
                .build();
    }
}
