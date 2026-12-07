package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionFaceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
public class HikvisionFaceSimulationController {

    private final EquipmentRepository equipmentRepository;
    private final SimulationEngineService simulationEngineService;
    private final HikvisionFaceService faceService;
    private final ObjectMapper objectMapper;

    public HikvisionFaceSimulationController(EquipmentRepository equipmentRepository,
                                             SimulationEngineService simulationEngineService,
                                             HikvisionFaceService faceService,
                                             ObjectMapper objectMapper) {
        this.equipmentRepository = equipmentRepository;
        this.simulationEngineService = simulationEngineService;
        this.faceService = faceService;
        this.objectMapper = objectMapper;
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

    // 1. POST FaceDataRecord (Multipart / Binary)
    @PostMapping(value = {"/equipment/{id}/ISAPI/Intelligent/FDLib/FaceDataRecord", "/ISAPI/Intelligent/FDLib/FaceDataRecord"},
            consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    public ResponseEntity<?> recordFaceMultipart(@PathVariable(value = "id", required = false) Long pathId,
                                                 @RequestParam(value = "devIndex", required = false) String devIndex,
                                                 @RequestPart(value = "FaceDataRecord", required = false) String faceDataRecordJson,
                                                 @RequestPart(value = "FaceImage", required = false) MultipartFile faceImage) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionFaceInfoDTO dto = null;
        if (faceDataRecordJson != null && !faceDataRecordJson.trim().isEmpty()) {
            try {
                dto = objectMapper.readValue(faceDataRecordJson, HikvisionFaceInfoDTO.class);
            } catch (Exception e) {
                return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Invalid FaceDataRecord JSON"));
            }
        }

        byte[] imgBytes = null;
        if (faceImage != null && !faceImage.isEmpty()) {
            try {
                imgBytes = faceImage.getBytes();
            } catch (IOException e) {
                return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Failed to read image bytes"));
            }
        }

        HikvisionResponseStatusDTO response = faceService.recordFace(eqId, dto, imgBytes);
        if (response.getStatusCode() != null && response.getStatusCode() != 1) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping(value = {"/equipment/{id}/ISAPI/Intelligent/FDLib/FaceDataRecord", "/ISAPI/Intelligent/FDLib/FaceDataRecord"},
            consumes = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<?> recordFaceJson(@PathVariable(value = "id", required = false) Long pathId,
                                            @RequestParam(value = "devIndex", required = false) String devIndex,
                                            @RequestBody(required = false) HikvisionFaceInfoDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        byte[] placeholderImage = "DUMMY_FACE_DATA".getBytes();
        HikvisionResponseStatusDTO response = faceService.recordFace(eqId, request, placeholderImage);
        if (response.getStatusCode() != null && response.getStatusCode() != 1) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    // 2. PUT FDSetUp (Multipart or JSON)
    @PutMapping(value = {"/equipment/{id}/ISAPI/Intelligent/FDLib/FDSetUp", "/ISAPI/Intelligent/FDLib/FDSetUp"},
            consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    public ResponseEntity<?> setUpFaceMultipart(@PathVariable(value = "id", required = false) Long pathId,
                                                @RequestParam(value = "devIndex", required = false) String devIndex,
                                                @RequestPart(value = "FPID", required = false) String fpidJson,
                                                @RequestPart(value = "FaceImage", required = false) MultipartFile faceImage) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionFPIDDTO dto = null;
        if (fpidJson != null && !fpidJson.trim().isEmpty()) {
            try {
                dto = objectMapper.readValue(fpidJson, HikvisionFPIDDTO.class);
            } catch (Exception e) {
                return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Invalid FPID JSON"));
            }
        }

        byte[] imgBytes = null;
        if (faceImage != null && !faceImage.isEmpty()) {
            try {
                imgBytes = faceImage.getBytes();
            } catch (IOException e) {
                return ResponseEntity.badRequest().body(HikvisionResponseStatusDTO.badParameters("Failed to read image bytes"));
            }
        }

        HikvisionResponseStatusDTO response = faceService.setUpFace(eqId, dto, imgBytes);
        if (response.getStatusCode() != null && response.getStatusCode() != 1) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    @PutMapping(value = {"/equipment/{id}/ISAPI/Intelligent/FDLib/FDSetUp", "/ISAPI/Intelligent/FDLib/FDSetUp"},
            consumes = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<?> setUpFaceJson(@PathVariable(value = "id", required = false) Long pathId,
                                           @RequestParam(value = "devIndex", required = false) String devIndex,
                                           @RequestBody(required = false) HikvisionFPIDDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        byte[] placeholderImage = "DUMMY_FACE_DATA".getBytes();
        HikvisionResponseStatusDTO response = faceService.setUpFace(eqId, request, placeholderImage);
        if (response.getStatusCode() != null && response.getStatusCode() != 1) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    // 3. GET Count
    @GetMapping({"/equipment/{id}/ISAPI/Intelligent/FDLib/Count", "/ISAPI/Intelligent/FDLib/Count"})
    public ResponseEntity<?> countFaces(@PathVariable(value = "id", required = false) Long pathId,
                                        @RequestParam(value = "devIndex", required = false) String devIndex) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionFaceInfoCountDTO response = faceService.countFaces(eqId);
        return ResponseEntity.ok(response);
    }

    // 4. POST FDSearch
    @PostMapping({"/equipment/{id}/ISAPI/Intelligent/FDLib/FDSearch", "/ISAPI/Intelligent/FDLib/FDSearch"})
    public ResponseEntity<?> searchFaces(@PathVariable(value = "id", required = false) Long pathId,
                                         @RequestParam(value = "devIndex", required = false) String devIndex,
                                         @RequestBody(required = false) HikvisionFaceInfoSearchCondDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionFaceInfoSearchDTO response = faceService.searchFaces(eqId, request);
        return ResponseEntity.ok(response);
    }

    // 5. PUT FDSearch/Delete
    @PutMapping({"/equipment/{id}/ISAPI/Intelligent/FDLib/FDSearch/Delete", "/ISAPI/Intelligent/FDLib/FDSearch/Delete"})
    public ResponseEntity<?> deleteFaces(@PathVariable(value = "id", required = false) Long pathId,
                                         @RequestParam(value = "devIndex", required = false) String devIndex,
                                         @RequestBody(required = false) HikvisionFaceInfoDelCondDTO request) {
        Long eqId = resolveEquipmentId(pathId, devIndex);
        ResponseEntity<?> validation = validateEquipment(eqId);
        if (validation != null) return validation;

        HikvisionResponseStatusDTO response = faceService.deleteFaces(eqId, request);
        if (response.getStatusCode() != null && response.getStatusCode() != 1) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    // 6. GET Picture Storage Endpoint
    @GetMapping({"/equipment/{id}/HikGatewayStorage/pic", "/HikGatewayStorage/pic"})
    public ResponseEntity<byte[]> getFaceImage(@PathVariable(value = "id", required = false) Long pathId,
                                               @RequestParam(value = "faceId", required = false) Long faceId) {
        if (faceId == null) {
            return ResponseEntity.notFound().build();
        }
        byte[] imageBytes = faceService.getFaceImageBytes(pathId, faceId);
        if (imageBytes == null || imageBytes.length == 0) {
            return ResponseEntity.notFound().build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_JPEG);
        return new ResponseEntity<>(imageBytes, headers, HttpStatus.OK);
    }
}
