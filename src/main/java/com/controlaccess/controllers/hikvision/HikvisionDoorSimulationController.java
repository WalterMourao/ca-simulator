package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.HikvisionAcsWorkStatusDTO;
import com.controlaccess.dto.hikvision.HikvisionRemoteControlDoorDTO;
import com.controlaccess.dto.hikvision.HikvisionResponseStatusDTO;
import com.controlaccess.models.AccessLog;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.AccessLogRepository;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionDoorService;
import com.controlaccess.services.hikvision.HikvisionEventSubscriptionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
public class HikvisionDoorSimulationController {

    private final EquipmentRepository equipmentRepository;
    private final SimulationEngineService simulationEngineService;
    private final HikvisionDoorService doorService;
    private final AccessLogRepository accessLogRepository;
    private final HikvisionEventSubscriptionService subscriptionService;

    public HikvisionDoorSimulationController(EquipmentRepository equipmentRepository,
                                             SimulationEngineService simulationEngineService,
                                             HikvisionDoorService doorService,
                                             AccessLogRepository accessLogRepository,
                                             HikvisionEventSubscriptionService subscriptionService) {
        this.equipmentRepository = equipmentRepository;
        this.simulationEngineService = simulationEngineService;
        this.doorService = doorService;
        this.accessLogRepository = accessLogRepository;
        this.subscriptionService = subscriptionService;
    }

    private Long resolveEquipmentId(Long pathId, String devIndex) {
        if (pathId != null) return pathId;
        if (devIndex != null && !devIndex.trim().isEmpty()) {
            try {
                return Long.parseLong(devIndex);
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private ResponseEntity<?> validateEquipment(Long equipmentId) {
        if (equipmentId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(HikvisionResponseStatusDTO.badParameters("devIndex or equipment ID is required"));
        }
        Equipment equipment = equipmentRepository.findById(equipmentId).orElse(null);
        if (equipment == null || !EquipmentBrand.HIKVISION.equals(equipment.getBrand())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(HikvisionResponseStatusDTO.notFound("Equipment not found or not Hikvision"));
        }
        if (!simulationEngineService.isRunning(equipmentId)) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        return null;
    }

    // 1. PUT RemoteControl/door/<doorId>
    @PutMapping({"/equipment/{id}/ISAPI/AccessControl/RemoteControl/door/{doorId}",
                 "/ISAPI/AccessControl/RemoteControl/door/{doorId}"})
    public ResponseEntity<?> remoteControlDoor(@PathVariable(value = "id", required = false) Long pathId,
                                               @PathVariable("doorId") Integer doorId,
                                               @RequestParam(value = "devIndex", required = false) String devIndex,
                                               @RequestBody(required = false) HikvisionRemoteControlDoorDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        if (doorId == null || doorId < 1 || doorId > 65535) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Invalid door ID (must be between 1 and 65535)"));
        }

        if (request == null || request.getRemoteControlDoor() == null ||
                request.getRemoteControlDoor().getCmd() == null || request.getRemoteControlDoor().getCmd().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Missing cmd in RemoteControlDoor payload"));
        }

        String cmd = request.getRemoteControlDoor().getCmd().trim();
        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();

        boolean executed = doorService.executeRemoteControl(equipment, doorId, cmd);
        if (!executed) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Unknown command: " + cmd));
        }

        // Auditoria em AccessLog
        try {
            AccessLog log = new AccessLog();
            log.setEquipment(equipment);
            log.setTimestamp(LocalDateTime.now());
            log.setPersonName("RemoteControl Door " + (doorId == 65535 ? "ALL" : doorId));
            log.setStatus(cmd.toUpperCase());
            accessLogRepository.save(log);
        } catch (Exception ignored) {}

        // Despacho em tempo real no stream de subscrição de eventos Hikvision
        try {
            String doorName = "Door " + (doorId == 65535 ? "ALL" : doorId);
            subscriptionService.publishAccessEvent(eqId, devIndex, doorName, 1, 75, null, null);
        } catch (Exception ignored) {}

        return ResponseEntity.ok(HikvisionResponseStatusDTO.ok());
    }

    // 2. GET AcsWorkStatus
    @GetMapping({"/equipment/{id}/ISAPI/AccessControl/AcsWorkStatus",
                 "/ISAPI/AccessControl/AcsWorkStatus"})
    public ResponseEntity<?> getAcsWorkStatus(@PathVariable(value = "id", required = false) Long pathId,
                                              @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();
        List<Integer> doorStatuses = doorService.getDoorStatusVector(equipment);

        HikvisionAcsWorkStatusDTO dto = HikvisionAcsWorkStatusDTO.builder()
                .acsWorkStatus(HikvisionAcsWorkStatusDTO.AcsWorkStatusData.builder()
                        .doorStatus(doorStatuses)
                        .build())
                .build();

        return ResponseEntity.ok(dto);
    }
}
