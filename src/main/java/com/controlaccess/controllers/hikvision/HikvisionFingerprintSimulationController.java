package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionFingerprintService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class HikvisionFingerprintSimulationController {

    private final EquipmentRepository equipmentRepository;
    private final SimulationEngineService simulationEngineService;
    private final HikvisionFingerprintService fingerprintService;

    public HikvisionFingerprintSimulationController(EquipmentRepository equipmentRepository,
                                                   SimulationEngineService simulationEngineService,
                                                   HikvisionFingerprintService fingerprintService) {
        this.equipmentRepository = equipmentRepository;
        this.simulationEngineService = simulationEngineService;
        this.fingerprintService = fingerprintService;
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

    // 1. POST FingerPrintDownload (Apply fingerprint parameters)
    @PostMapping({"/equipment/{id}/ISAPI/AccessControl/FingerPrintDownload", "/ISAPI/AccessControl/FingerPrintDownload"})
    public ResponseEntity<?> downloadFingerprint(@PathVariable(value = "id", required = false) Long pathId,
                                                @RequestParam(value = "devIndex", required = false) String devIndex,
                                                @RequestBody(required = false) HikvisionFingerPrintCfgDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionResponseStatusDTO status = fingerprintService.downloadFingerprint(eqId, request);
        return ResponseEntity.ok(status);
    }

    // 2. GET FingerPrintProgress (Get applying progress)
    @GetMapping({"/equipment/{id}/ISAPI/AccessControl/FingerPrintProgress", "/ISAPI/AccessControl/FingerPrintProgress"})
    public ResponseEntity<?> getFingerprintProgress(@PathVariable(value = "id", required = false) Long pathId,
                                                   @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionFingerPrintStatusDTO progress = fingerprintService.getFingerprintProgress(eqId);
        return ResponseEntity.ok(progress);
    }

    // 3. POST FingerPrintModify (Edit fingerprint parameters)
    @PostMapping({"/equipment/{id}/ISAPI/AccessControl/FingerPrintModify", "/ISAPI/AccessControl/FingerPrintModify"})
    public ResponseEntity<?> modifyFingerprint(@PathVariable(value = "id", required = false) Long pathId,
                                              @RequestParam(value = "devIndex", required = false) String devIndex,
                                              @RequestBody(required = false) HikvisionFingerPrintModifyDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionResponseStatusDTO status = fingerprintService.modifyFingerprint(eqId, request);
        return ResponseEntity.ok(status);
    }

    // 4. POST FingerPrintUpload (Search for fingerprint information)
    @PostMapping({"/equipment/{id}/ISAPI/AccessControl/FingerPrintUpload", "/ISAPI/AccessControl/FingerPrintUpload"})
    public ResponseEntity<?> uploadFingerprints(@PathVariable(value = "id", required = false) Long pathId,
                                               @RequestParam(value = "devIndex", required = false) String devIndex,
                                               @RequestBody(required = false) HikvisionFingerPrintCondDTO cond) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionFingerPrintInfoDTO info = fingerprintService.uploadFingerprints(eqId, cond);
        return ResponseEntity.ok(info);
    }

    // 5. PUT FingerPrint/Delete (Delete fingerprint information)
    @PutMapping({"/equipment/{id}/ISAPI/AccessControl/FingerPrint/Delete", "/ISAPI/AccessControl/FingerPrint/Delete"})
    public ResponseEntity<?> deleteFingerprints(@PathVariable(value = "id", required = false) Long pathId,
                                               @RequestParam(value = "devIndex", required = false) String devIndex,
                                               @RequestBody(required = false) HikvisionFingerPrintDeleteDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionResponseStatusDTO status = fingerprintService.deleteFingerprints(eqId, request);
        return ResponseEntity.ok(status);
    }

    // 6. GET FingerPrint/DeleteProcess (Get deleting progress)
    @GetMapping({"/equipment/{id}/ISAPI/AccessControl/FingerPrint/DeleteProcess", "/ISAPI/AccessControl/FingerPrint/DeleteProcess"})
    public ResponseEntity<?> getDeleteProcess(@PathVariable(value = "id", required = false) Long pathId,
                                             @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionFingerPrintDeleteProcessDTO process = fingerprintService.getDeleteProcess(eqId);
        return ResponseEntity.ok(process);
    }

    // 7. POST CaptureFingerPrint (Collect fingerprint data)
    @PostMapping({"/equipment/{id}/ISAPI/AccessControl/CaptureFingerPrint", "/ISAPI/AccessControl/CaptureFingerPrint"})
    public ResponseEntity<?> captureFingerprint(@PathVariable(value = "id", required = false) Long pathId,
                                                @RequestParam(value = "devIndex", required = false) String devIndex,
                                                @RequestBody(required = false) HikvisionCaptureFingerPrintCondDTO cond) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionCaptureFingerPrintDTO capture = fingerprintService.captureFingerprint(eqId, cond);
        return ResponseEntity.ok(capture);
    }

    // 8. Capabilities
    @GetMapping({"/equipment/{id}/ISAPI/AccessControl/CaptureFingerPrint/capabilities", "/ISAPI/AccessControl/CaptureFingerPrint/capabilities"})
    public ResponseEntity<?> getCaptureFingerPrintCapabilities(@PathVariable(value = "id", required = false) Long pathId,
                                                               @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        return ResponseEntity.ok(fingerprintService.getCaptureFingerPrintCapabilities(eqId));
    }

    @GetMapping({"/equipment/{id}/ISAPI/AccessControl/FingerPrintCfg/capabilities", "/ISAPI/AccessControl/FingerPrintCfg/capabilities"})
    public ResponseEntity<?> getFingerPrintCfgCapabilities(@PathVariable(value = "id", required = false) Long pathId,
                                                           @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        return ResponseEntity.ok(fingerprintService.getFingerPrintCfgCapabilities(eqId));
    }

    @GetMapping({"/equipment/{id}/ISAPI/AccessControl/FingerPrint/Delete/capabilities", "/ISAPI/AccessControl/FingerPrint/Delete/capabilities"})
    public ResponseEntity<?> getFingerPrintDeleteCapabilities(@PathVariable(value = "id", required = false) Long pathId,
                                                              @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        return ResponseEntity.ok(fingerprintService.getFingerPrintDeleteCapabilities(eqId));
    }
}
