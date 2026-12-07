package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionPersonService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class HikvisionPersonSimulationController {

    private final EquipmentRepository equipmentRepository;
    private final SimulationEngineService simulationEngineService;
    private final HikvisionPersonService personService;

    public HikvisionPersonSimulationController(EquipmentRepository equipmentRepository,
                                               SimulationEngineService simulationEngineService,
                                               HikvisionPersonService personService) {
        this.equipmentRepository = equipmentRepository;
        this.simulationEngineService = simulationEngineService;
        this.personService = personService;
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

    // 1. GET Capabilities
    @GetMapping({"/equipment/{id}/ISAPI/AccessControl/capabilities", "/ISAPI/AccessControl/capabilities"})
    public ResponseEntity<?> getCapabilities(@PathVariable(value = "id", required = false) Long pathId,
                                             @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        return ResponseEntity.ok(personService.getCapabilities(eqId));
    }

    // 2. POST UserInfo/Record (Add Persons)
    @PostMapping({"/equipment/{id}/ISAPI/AccessControl/UserInfo/Record", "/ISAPI/AccessControl/UserInfo/Record"})
    public ResponseEntity<?> recordPersons(@PathVariable(value = "id", required = false) Long pathId,
                                           @RequestParam(value = "devIndex", required = false) String devIndex,
                                           @RequestBody(required = false) HikvisionUserInfoListDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        if (request == null || request.getUserInfo() == null || request.getUserInfo().isEmpty()) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("No person records provided"));
        }
        if (request.getUserInfo().size() > 30) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Up to 30 persons can be added for one time"));
        }

        try {
            HikvisionUserInfoOutListDTO response = personService.recordPersons(eqId, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters(e.getMessage()));
        }
    }

    // 3. PUT UserInfo/Modify (Edit Person)
    @PutMapping({"/equipment/{id}/ISAPI/AccessControl/UserInfo/Modify", "/ISAPI/AccessControl/UserInfo/Modify"})
    public ResponseEntity<?> modifyPerson(@PathVariable(value = "id", required = false) Long pathId,
                                          @RequestParam(value = "devIndex", required = false) String devIndex,
                                          @RequestBody(required = false) HikvisionEditUserInfoDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        if (request == null || request.getUserInfo() == null || request.getUserInfo().getEmployeeNo() == null || request.getUserInfo().getEmployeeNo().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("employeeNo is required"));
        }

        HikvisionResponseStatusDTO status = personService.modifyPerson(eqId, request);
        if ("notFound".equals(status.getSubStatusCode())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(status);
        }
        return ResponseEntity.ok(status);
    }

    // 4. GET UserInfo/Count (Count Persons)
    @GetMapping({"/equipment/{id}/ISAPI/AccessControl/UserInfo/Count", "/ISAPI/AccessControl/UserInfo/Count"})
    public ResponseEntity<?> countPersons(@PathVariable(value = "id", required = false) Long pathId,
                                          @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        return ResponseEntity.ok(personService.getPersonCount(eqId));
    }

    // 5. POST UserInfo/Search (Search Persons)
    @PostMapping({"/equipment/{id}/ISAPI/AccessControl/UserInfo/Search", "/ISAPI/AccessControl/UserInfo/Search"})
    public ResponseEntity<?> searchPersons(@PathVariable(value = "id", required = false) Long pathId,
                                           @RequestParam(value = "devIndex", required = false) String devIndex,
                                           @RequestBody(required = false) HikvisionUserInfoSearchCondDTO searchCond) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        return ResponseEntity.ok(personService.searchPersons(eqId, searchCond));
    }

    // 6. PUT UserInfoDetail/Delete (Delete Persons)
    @PutMapping({"/equipment/{id}/ISAPI/AccessControl/UserInfoDetail/Delete", "/ISAPI/AccessControl/UserInfoDetail/Delete"})
    public ResponseEntity<?> deletePersons(@PathVariable(value = "id", required = false) Long pathId,
                                           @RequestParam(value = "devIndex", required = false) String devIndex,
                                           @RequestBody(required = false) HikvisionUserInfoDetailDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        if (request == null || request.getUserInfoDetail() == null) {
            return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("UserInfoDetail is required"));
        }

        HikvisionResponseStatusDTO status = personService.deletePersons(eqId, request);
        return ResponseEntity.ok(status);
    }

    // 7. GET UserInfoDetail/DeleteProcess (Delete Progress)
    @GetMapping({"/equipment/{id}/ISAPI/AccessControl/UserInfoDetail/DeleteProcess", "/ISAPI/AccessControl/UserInfoDetail/DeleteProcess"})
    public ResponseEntity<?> deleteProcess(@PathVariable(value = "id", required = false) Long pathId,
                                           @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        return ResponseEntity.ok(personService.getDeleteProcess(eqId));
    }
}
