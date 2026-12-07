package com.controlaccess.controllers.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.controlId.ControlIdObjectCatalog;
import com.controlaccess.models.controlId.ControlIdObjectRecord;
import com.controlaccess.models.controlId.ControlIdObjectSchemaDefinition;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.controlId.ControlIdObjectSchemaRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Controller
@RequestMapping("/controlid-objects")
public class ControlIdObjectManagementController {

    private static final Logger logger = LoggerFactory.getLogger(ControlIdObjectManagementController.class);

    private final ControlIdObjectSchemaRepository objectSchemaRepository;
    private final EquipmentRepository equipmentRepository;
    private final ObjectMapper objectMapper;

    public ControlIdObjectManagementController(ControlIdObjectSchemaRepository objectSchemaRepository,
                                               EquipmentRepository equipmentRepository,
                                               ObjectMapper objectMapper) {
        this.objectSchemaRepository = objectSchemaRepository;
        this.equipmentRepository = equipmentRepository;
        this.objectMapper = objectMapper;
    }

    private List<Equipment> getActiveControlIdEquipments() {
        return equipmentRepository.findByActiveTrue().stream()
                .filter(e -> EquipmentBrand.CONTROL_ID.equals(e.getBrand()))
                .toList();
    }

    @GetMapping
    public String index(@RequestParam(value = "equipmentId", required = false) Long equipmentId,
                        @RequestParam(value = "objectType", required = false) String objectType,
                        Model model) {
        List<Equipment> equipments = getActiveControlIdEquipments();
        model.addAttribute("equipments", equipments);
        model.addAttribute("catalogObjects", ControlIdObjectCatalog.ALL_OBJECTS);
        model.addAttribute("selectedEquipmentId", equipmentId);
        model.addAttribute("selectedObjectType", objectType);

        if (equipmentId != null) {
            Equipment eq = equipmentRepository.findById(equipmentId).orElse(null);
            if (eq != null && EquipmentBrand.CONTROL_ID.equals(eq.getBrand()) && eq.isActive()) {
                model.addAttribute("equipment", eq);
                if (objectType != null && !objectType.trim().isEmpty() && ControlIdObjectCatalog.isValidObject(objectType.trim())) {
                    List<ControlIdObjectRecord> items = objectSchemaRepository.findByObject(eq, objectType.trim());
                    model.addAttribute("items", items);
                } else {
                    model.addAttribute("items", Collections.emptyList());
                }
            } else {
                model.addAttribute("items", Collections.emptyList());
            }
        } else {
            model.addAttribute("items", Collections.emptyList());
        }

        return "controlid-objects/index";
    }

    @GetMapping("/search-types")
    @ResponseBody
    public List<String> searchTypes(@RequestParam(value = "q", required = false, defaultValue = "") String query) {
        String filter = query.trim().toLowerCase();
        if (filter.isEmpty()) {
            return ControlIdObjectCatalog.ALL_OBJECTS;
        }
        return ControlIdObjectCatalog.ALL_OBJECTS.stream()
                .filter(name -> name.toLowerCase().contains(filter))
                .toList();
    }

    @GetMapping("/schema")
    @ResponseBody
    public ResponseEntity<?> getSchema(@RequestParam(value = "objectType", required = false) String objectType) {
        if (objectType != null && !objectType.trim().isEmpty()) {
            String normalized = objectType.trim().toLowerCase();
            return ResponseEntity.ok(Map.of(
                    "objectType", normalized,
                    "fields", ControlIdObjectSchemaDefinition.getFieldsForObject(normalized)
            ));
        }
        return ResponseEntity.ok(ControlIdObjectSchemaDefinition.getAllSchemas());
    }

    @GetMapping("/items")
    public String getItems(@RequestParam("equipmentId") Long equipmentId,
                           @RequestParam("objectType") String objectType,
                           Model model) {
        Equipment eq = equipmentRepository.findById(equipmentId).orElse(null);
        if (eq == null || !EquipmentBrand.CONTROL_ID.equals(eq.getBrand()) || !eq.isActive()) {
            model.addAttribute("error", "Equipamento Control iD não encontrado ou inativo.");
            model.addAttribute("items", Collections.emptyList());
            return "controlid-objects/fragments/object_list";
        }

        if (objectType == null || objectType.trim().isEmpty() || !ControlIdObjectCatalog.isValidObject(objectType.trim())) {
            model.addAttribute("error", "Tipo de objeto inválido ou desconhecido.");
            model.addAttribute("items", Collections.emptyList());
            return "controlid-objects/fragments/object_list";
        }

        String normalizedType = objectType.trim();
        List<ControlIdObjectRecord> items = objectSchemaRepository.findByObject(eq, normalizedType);
        model.addAttribute("items", items);
        model.addAttribute("equipment", eq);
        model.addAttribute("selectedObjectType", normalizedType);

        return "controlid-objects/fragments/object_list";
    }

    @PostMapping("/save")
    @ResponseBody
    public ResponseEntity<?> saveObject(@RequestParam("equipmentId") Long equipmentId,
                                        @RequestParam("objectType") String objectType,
                                        @RequestParam(value = "id", required = false) Long id,
                                        @RequestBody String jsonContent) {
        Equipment eq = equipmentRepository.findById(equipmentId).orElse(null);
        if (eq == null || !EquipmentBrand.CONTROL_ID.equals(eq.getBrand()) || !eq.isActive()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "error", "Equipamento Control iD inválido ou inativo."));
        }

        if (objectType == null || objectType.trim().isEmpty() || !ControlIdObjectCatalog.isValidObject(objectType.trim())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "error", "Tipo de objeto Control iD não suportado: " + objectType));
        }

        String normalizedType = objectType.trim();
        Map<String, Object> valuesMap;
        try {
            valuesMap = objectMapper.readValue(jsonContent, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "error", "JSON malformado ou inválido: " + e.getMessage()));
        }

        // Validação de conformidade dos campos conforme o catálogo oficial
        Optional<String> validationError = ControlIdObjectSchemaDefinition.validatePayloadKeys(normalizedType, valuesMap);
        if (validationError.isPresent()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "error", validationError.get()));
        }

        if (id != null) {
            valuesMap.put("id", id);
        }

        try {
            ControlIdObjectRecord saved = objectSchemaRepository.save(eq, normalizedType, valuesMap);
            Long effectiveId = saved.resolveObjectId();
            return ResponseEntity.ok(Map.of("success", true, "id", effectiveId, "record", saved));
        } catch (Exception e) {
            logger.error("Erro ao salvar objeto {} no equipamento {}: {}", normalizedType, equipmentId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", "Falha ao persistir registro: " + e.getMessage()));
        }
    }

    @DeleteMapping("/delete")
    @ResponseBody
    public ResponseEntity<?> deleteObject(@RequestParam("equipmentId") Long equipmentId,
                                          @RequestParam("objectType") String objectType,
                                          @RequestParam("id") Long id) {
        Equipment eq = equipmentRepository.findById(equipmentId).orElse(null);
        if (eq == null || !EquipmentBrand.CONTROL_ID.equals(eq.getBrand()) || !eq.isActive()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "error", "Equipamento inválido."));
        }

        int deleted = objectSchemaRepository.deleteByIdAndObject(eq, id, objectType);
        if (deleted > 0) {
            return ResponseEntity.ok(Map.of("success", true, "deletedId", id));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("success", false, "error", "Registro não encontrado para exclusão."));
        }
    }
}
