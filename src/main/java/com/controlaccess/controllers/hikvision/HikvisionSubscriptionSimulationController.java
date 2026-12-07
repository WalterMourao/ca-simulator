package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.AccessLog;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.AccessLogRepository;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionDoorService;
import com.controlaccess.services.hikvision.HikvisionEventSubscriptionService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

@RestController
public class HikvisionSubscriptionSimulationController {

    private final EquipmentRepository equipmentRepository;
    private final SimulationEngineService simulationEngineService;
    private final HikvisionDoorService doorService;
    private final AccessLogRepository accessLogRepository;
    private final HikvisionEventSubscriptionService subscriptionService;

    public HikvisionSubscriptionSimulationController(EquipmentRepository equipmentRepository,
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

    // 1. POST subscribeDeviceMgmt (suporta streaming multipart/mixed e retorno JSON direto)
    @PostMapping({"/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt",
                  "/ISAPI/Event/notification/subscribeDeviceMgmt"})
    public Object subscribeDeviceMgmt(@PathVariable(value = "id", required = false) Long pathId,
                                      @RequestParam(value = "devIndex", required = false) String devIndex,
                                      @RequestHeader(value = "Accept", required = false) String acceptHeader,
                                      @RequestBody(required = false) HikvisionSubscribeDeviceMgmtDTO request,
                                      HttpServletResponse response) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();
        String eventMode = (request != null && request.getSubscribeDeviceMgmt() != null && request.getSubscribeDeviceMgmt().getEventMode() != null) ?
                request.getSubscribeDeviceMgmt().getEventMode() : "all";
        String defenceMode = (request != null && request.getSubscribeDeviceMgmt() != null && request.getSubscribeDeviceMgmt().getDefenceMode() != null) ?
                request.getSubscribeDeviceMgmt().getDefenceMode() : "all";

        Long subId = doorService.createOrUpdateSubscription(equipment, eventMode, defenceMode);

        try {
            AccessLog log = new AccessLog();
            log.setEquipment(equipment);
            log.setTimestamp(LocalDateTime.now());
            log.setPersonName("Event Subscription " + subId);
            log.setStatus("SUBSCRIBED");
            accessLogRepository.save(log);
        } catch (Exception ignored) {}

        // Se o cliente explicitamente solicita apenas JSON simples (sem multipart e sem wildcard */*)
        if (acceptHeader != null && acceptHeader.contains("application/json") && !acceptHeader.contains("multipart") && !acceptHeader.contains("*/*")) {
            return HikvisionSubscribeDeviceMgmtRspDTO.builder()
                    .subscribeDeviceMgmtRsp(HikvisionSubscribeDeviceMgmtRspDTO.SubscribeDeviceMgmtRspData.builder()
                            .id(subId)
                            .build())
                    .build();
        }

        // Fluxo padrão multipart/mixed contínuo conforme seção 4.4.1
        response.setContentType("multipart/mixed; boundary=" + HikvisionEventSubscriptionService.BOUNDARY);
        return subscriptionService.createStreamingSession(eqId, subId, devIndex, eventMode, defenceMode);
    }

    // 2. GET subscribeDeviceMgmt/<ID>/queryStatus
    @GetMapping({"/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt/{subId}/queryStatus",
                 "/ISAPI/Event/notification/subscribeDeviceMgmt/{subId}/queryStatus"})
    public ResponseEntity<?> querySubscriptionStatus(@PathVariable(value = "id", required = false) Long pathId,
                                                     @PathVariable("subId") Long subId,
                                                     @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();
        if (!doorService.hasSubscription(equipment, subId)) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Subscription ID not found: " + subId));
        }

        String targetDevIndex = (devIndex != null && !devIndex.trim().isEmpty()) ? devIndex : String.valueOf(eqId);

        HikvisionSubscribeQueryStatusDTO dto = HikvisionSubscribeQueryStatusDTO.builder()
                .subscribeQueryStatusList(Collections.singletonList(
                        HikvisionSubscribeQueryStatusDTO.QueryStatusItem.builder()
                                .dev(HikvisionSubscribeQueryStatusDTO.DevData.builder()
                                        .devIndex(targetDevIndex)
                                        .status("continue")
                                        .build())
                                .id(subId)
                                .status("success")
                                .build()
                ))
                .build();

        return ResponseEntity.ok(dto);
    }

    // 3. POST subscribeDeviceMgmt/<ID>/devIndex/<uuid> (adição de dispositivo granular)
    @PostMapping({"/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt/{subId}/devIndex/{uuid}",
                  "/ISAPI/Event/notification/subscribeDeviceMgmt/{subId}/devIndex/{uuid}"})
    public ResponseEntity<?> addDeviceToSubscription(@PathVariable(value = "id", required = false) Long pathId,
                                                     @PathVariable("subId") Long subId,
                                                     @PathVariable("uuid") String uuid,
                                                     @RequestParam(value = "devIndex", required = false) String devIndex,
                                                     @RequestBody(required = false) HikvisionSubscribeDevEventDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();
        if (!doorService.hasSubscription(equipment, subId)) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Subscription ID not found: " + subId));
        }

        String uploadMode = (request != null && request.getSubscribeDevEvent() != null) ?
                request.getSubscribeDevEvent().getUploadMode() : "all";

        boolean added = subscriptionService.addDeviceToSubscription(subId, uuid, uploadMode);
        if (!added) {
            // No modo "all", conforme 4.4.1 o passo não é suportado
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Device-level subscription not supported when eventMode is all or session not active"));
        }

        return ResponseEntity.ok(HikvisionResponseStatusDTO.ok());
    }

    // 4. GET subscribeDeviceMgmt/<ID>/devIndex/<uuid> (consulta de dispositivo granular)
    @GetMapping({"/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt/{subId}/devIndex/{uuid}",
                 "/ISAPI/Event/notification/subscribeDeviceMgmt/{subId}/devIndex/{uuid}"})
    public ResponseEntity<?> getDeviceSubscription(@PathVariable(value = "id", required = false) Long pathId,
                                                   @PathVariable("subId") Long subId,
                                                   @PathVariable("uuid") String uuid,
                                                   @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();
        if (!doorService.hasSubscription(equipment, subId)) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Subscription ID not found: " + subId));
        }

        Optional<HikvisionSubscribeDevEventDTO> opt = subscriptionService.getSubscribedDevice(subId, uuid);
        if (opt.isPresent()) {
            return ResponseEntity.ok(opt.get());
        } else {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Device not subscribed in session: " + uuid));
        }
    }

    // 5. DELETE unSubscribeDeviceMgmt/<ID>/devIndex/<uuid> (remoção de dispositivo granular)
    @DeleteMapping({"/equipment/{id}/ISAPI/Event/notification/unSubscribeDeviceMgmt/{subId}/devIndex/{uuid}",
                    "/ISAPI/Event/notification/unSubscribeDeviceMgmt/{subId}/devIndex/{uuid}"})
    public ResponseEntity<?> unSubscribeDeviceSpecific(@PathVariable(value = "id", required = false) Long pathId,
                                                       @PathVariable("subId") Long subId,
                                                       @PathVariable("uuid") String uuid,
                                                       @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();
        if (!doorService.hasSubscription(equipment, subId)) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Subscription ID not found: " + subId));
        }

        boolean removed = subscriptionService.removeDeviceFromSubscription(subId, uuid);
        if (!removed) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Device-level unsubscription not supported when eventMode is all or device not found"));
        }

        return ResponseEntity.ok(HikvisionResponseStatusDTO.ok());
    }

    // 6. DELETE unSubscribeDeviceMgmt/<ID> (cancelamento total da subscrição)
    @DeleteMapping({"/equipment/{id}/ISAPI/Event/notification/unSubscribeDeviceMgmt/{subId}",
                    "/ISAPI/Event/notification/unSubscribeDeviceMgmt/{subId}"})
    public ResponseEntity<?> unSubscribeDeviceMgmt(@PathVariable(value = "id", required = false) Long pathId,
                                                   @PathVariable("subId") Long subId,
                                                   @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        Equipment equipment = equipmentRepository.findById(eqId).orElseThrow();
        boolean removed = doorService.removeSubscription(equipment, subId);
        if (!removed) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Subscription ID not found: " + subId));
        }

        subscriptionService.closeSession(subId);

        try {
            AccessLog log = new AccessLog();
            log.setEquipment(equipment);
            log.setTimestamp(LocalDateTime.now());
            log.setPersonName("Event Subscription " + subId);
            log.setStatus("UNSUBSCRIBED");
            accessLogRepository.save(log);
        } catch (Exception ignored) {}

        return ResponseEntity.ok(HikvisionResponseStatusDTO.ok());
    }
}
