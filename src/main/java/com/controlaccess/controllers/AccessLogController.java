package com.controlaccess.controllers;

import com.controlaccess.models.AccessLog;
import com.controlaccess.services.AccessLogService;
import com.controlaccess.services.EquipmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/logs")
public class AccessLogController {

    private final AccessLogService accessLogService;
    private final EquipmentService equipmentService;

    public AccessLogController(AccessLogService accessLogService, EquipmentService equipmentService) {
        this.accessLogService = accessLogService;
        this.equipmentService = equipmentService;
    }

    @GetMapping
    public String listLogs(@RequestParam(required = false) Long equipmentId, Model model) {
        List<AccessLog> logs = (equipmentId != null)
                ? accessLogService.getLogsByEquipmentId(equipmentId)
                : accessLogService.getAllLogs();

        model.addAttribute("logs", logs);
        model.addAttribute("equipments", equipmentService.findAllActive());
        model.addAttribute("selectedEquipmentId", equipmentId);
        return "logs/list";
    }
}
