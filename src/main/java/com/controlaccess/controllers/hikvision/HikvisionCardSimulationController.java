package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionCardService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class HikvisionCardSimulationController {

    private final EquipmentRepository equipmentRepository;
    private final SimulationEngineService simulationEngineService;
    private final HikvisionCardService cardService;

    public HikvisionCardSimulationController(EquipmentRepository equipmentRepository,
                                            SimulationEngineService simulationEngineService,
                                            HikvisionCardService cardService) {
        this.equipmentRepository = equipmentRepository;
        this.simulationEngineService = simulationEngineService;
        this.cardService = cardService;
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

    // 1. POST CardInfo/Record (Add / Link Card to Person)
    @PostMapping({"/equipment/{id}/ISAPI/AccessControl/CardInfo/Record", "/ISAPI/AccessControl/CardInfo/Record"})
    public ResponseEntity<?> recordCard(@PathVariable(value = "id", required = false) Long pathId,
                                        @RequestParam(value = "devIndex", required = false) String devIndex,
                                        @RequestBody(required = false) HikvisionCardInfoDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionResponseStatusDTO response = cardService.recordCard(eqId, request);
        if (response.getStatusCode() != null && response.getStatusCode() != 1) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    // 2. PUT CardInfo/Modify (Edit Card Information)
    @PutMapping({"/equipment/{id}/ISAPI/AccessControl/CardInfo/Modify", "/ISAPI/AccessControl/CardInfo/Modify"})
    public ResponseEntity<?> modifyCard(@PathVariable(value = "id", required = false) Long pathId,
                                        @RequestParam(value = "devIndex", required = false) String devIndex,
                                        @RequestBody(required = false) HikvisionCardInfoDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionResponseStatusDTO response = cardService.modifyCard(eqId, request);
        if (response.getStatusCode() != null && response.getStatusCode() != 1) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    // 3. PUT CardInfo/Delete (Delete Cards)
    @PutMapping({"/equipment/{id}/ISAPI/AccessControl/CardInfo/Delete", "/ISAPI/AccessControl/CardInfo/Delete"})
    public ResponseEntity<?> deleteCards(@PathVariable(value = "id", required = false) Long pathId,
                                         @RequestParam(value = "devIndex", required = false) String devIndex,
                                         @RequestBody(required = false) HikvisionCardInfoDelCondDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionResponseStatusDTO response = cardService.deleteCards(eqId, request);
        if (response.getStatusCode() != null && response.getStatusCode() != 1) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    // 4. GET CardInfo/Count (Count Cards)
    @GetMapping({"/equipment/{id}/ISAPI/AccessControl/CardInfo/Count", "/ISAPI/AccessControl/CardInfo/Count"})
    public ResponseEntity<?> countCards(@PathVariable(value = "id", required = false) Long pathId,
                                        @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        return ResponseEntity.ok(cardService.countCards(eqId));
    }

    // 5. POST CardInfo/Search (Search Cards)
    @PostMapping({"/equipment/{id}/ISAPI/AccessControl/CardInfo/Search", "/ISAPI/AccessControl/CardInfo/Search"})
    public ResponseEntity<?> searchCards(@PathVariable(value = "id", required = false) Long pathId,
                                         @RequestParam(value = "devIndex", required = false) String devIndex,
                                         @RequestBody(required = false) HikvisionCardInfoSearchCondDTO condition) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        return ResponseEntity.ok(cardService.searchCards(eqId, condition));
    }
}
