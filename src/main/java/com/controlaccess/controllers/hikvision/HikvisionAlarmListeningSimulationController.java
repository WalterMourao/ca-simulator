package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.HikvisionHttpHostNotificationListDTO;
import com.controlaccess.dto.hikvision.HikvisionResponseStatusDTO;
import com.controlaccess.models.AccessLog;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.AccessLogRepository;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionAlarmListeningService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
public class HikvisionAlarmListeningSimulationController {

    private final EquipmentRepository equipmentRepository;
    private final SimulationEngineService simulationEngineService;
    private final HikvisionAlarmListeningService alarmListeningService;
    private final AccessLogRepository accessLogRepository;

    public HikvisionAlarmListeningSimulationController(EquipmentRepository equipmentRepository,
                                                      SimulationEngineService simulationEngineService,
                                                      HikvisionAlarmListeningService alarmListeningService,
                                                      AccessLogRepository accessLogRepository) {
        this.equipmentRepository = equipmentRepository;
        this.simulationEngineService = simulationEngineService;
        this.alarmListeningService = alarmListeningService;
        this.accessLogRepository = accessLogRepository;
    }

    private Long resolveEquipmentId(Long pathId, String devIndex) {
        if (pathId != null) return pathId;
        if (devIndex != null && !devIndex.trim().isEmpty()) {
            try {
                return Long.parseLong(devIndex.trim());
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

    // 1. GET /ISAPI/Event/notification/httpHosts
    @GetMapping({"/equipment/{id}/ISAPI/Event/notification/httpHosts",
                 "/ISAPI/Event/notification/httpHosts"})
    public ResponseEntity<?> getAlarmListeningHosts(@PathVariable(value = "id", required = false) Long pathId,
                                                    @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();
        HikvisionHttpHostNotificationListDTO dto = alarmListeningService.getListeningServerDTO(equipment);
        return ResponseEntity.ok(dto);
    }

    // 2. POST /ISAPI/Event/notification/httpHosts
    @PostMapping({"/equipment/{id}/ISAPI/Event/notification/httpHosts",
                  "/ISAPI/Event/notification/httpHosts"})
    public ResponseEntity<?> addAlarmListeningHosts(@PathVariable(value = "id", required = false) Long pathId,
                                                    @RequestParam(value = "devIndex", required = false) String devIndex,
                                                    @RequestBody(required = false) HikvisionHttpHostNotificationListDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();
        try {
            alarmListeningService.addOrUpdateListeningServers(equipment, request);

            try {
                AccessLog log = new AccessLog();
                log.setEquipment(equipment);
                log.setTimestamp(LocalDateTime.now());
                log.setPersonName("Alarm Listening Config");
                log.setStatus("HOSTS_ADDED");
                accessLogRepository.save(log);
            } catch (Exception ignored) {}

            return ResponseEntity.ok(HikvisionResponseStatusDTO.ok("/ISAPI/Event/notification/httpHosts?format=json"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(HikvisionResponseStatusDTO.badParameters(e.getMessage()));
        }
    }

    // 3. PUT /ISAPI/Event/notification/httpHosts
    @PutMapping({"/equipment/{id}/ISAPI/Event/notification/httpHosts",
                 "/ISAPI/Event/notification/httpHosts"})
    public ResponseEntity<?> setAlarmListeningHosts(@PathVariable(value = "id", required = false) Long pathId,
                                                    @RequestParam(value = "devIndex", required = false) String devIndex,
                                                    @RequestBody(required = false) HikvisionHttpHostNotificationListDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();
        try {
            alarmListeningService.setListeningServers(equipment, request);

            try {
                AccessLog log = new AccessLog();
                log.setEquipment(equipment);
                log.setTimestamp(LocalDateTime.now());
                log.setPersonName("Alarm Listening Config");
                log.setStatus("HOSTS_UPDATED");
                accessLogRepository.save(log);
            } catch (Exception ignored) {}

            return ResponseEntity.ok(HikvisionResponseStatusDTO.ok("/ISAPI/Event/notification/httpHosts?format=json"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(HikvisionResponseStatusDTO.badParameters(e.getMessage()));
        }
    }

    // 4. DELETE /ISAPI/Event/notification/httpHosts
    @DeleteMapping({"/equipment/{id}/ISAPI/Event/notification/httpHosts",
                    "/ISAPI/Event/notification/httpHosts"})
    public ResponseEntity<?> deleteAlarmListeningHosts(@PathVariable(value = "id", required = false) Long pathId,
                                                       @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();
        alarmListeningService.deleteAllListeningServers(equipment);

        try {
            AccessLog log = new AccessLog();
            log.setEquipment(equipment);
            log.setTimestamp(LocalDateTime.now());
            log.setPersonName("Alarm Listening Config");
            log.setStatus("HOSTS_DELETED");
            accessLogRepository.save(log);
        } catch (Exception ignored) {}

        return ResponseEntity.ok(HikvisionResponseStatusDTO.ok("/ISAPI/Event/notification/httpHosts?format=json"));
    }
}
