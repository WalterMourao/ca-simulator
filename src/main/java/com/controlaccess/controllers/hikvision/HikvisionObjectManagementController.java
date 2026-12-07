package com.controlaccess.controllers.hikvision;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.hikvision.HikvisionObjectRecord;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionObjectSchemaRepository;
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
@RequestMapping("/hikvision/objects")
public class HikvisionObjectManagementController {

    private static final Logger logger = LoggerFactory.getLogger(HikvisionObjectManagementController.class);

    private final HikvisionObjectSchemaRepository objectSchemaRepository;
    private final EquipmentRepository equipmentRepository;
    private final ObjectMapper objectMapper;

    public static final List<String> COMMON_HIKVISION_OBJECTS = List.of(
            "door", "subscription", "holidayGroup", "holidayPlan", "planTemplate", "weekPlan"
    );

    public HikvisionObjectManagementController(HikvisionObjectSchemaRepository objectSchemaRepository,
                                               EquipmentRepository equipmentRepository,
                                               ObjectMapper objectMapper) {
        this.objectSchemaRepository = objectSchemaRepository;
        this.equipmentRepository = equipmentRepository;
        this.objectMapper = objectMapper;
    }

    private List<Equipment> getActiveHikvisionEquipments() {
        return equipmentRepository.findByActiveTrue().stream()
                .filter(e -> EquipmentBrand.HIKVISION.equals(e.getBrand()))
                .toList();
    }

    @GetMapping
    public String index(@RequestParam(value = "equipmentId", required = false) Long equipmentId,
                        @RequestParam(value = "objectType", required = false) String objectType,
                        Model model) {
        List<Equipment> equipments = getActiveHikvisionEquipments();
        model.addAttribute("equipments", equipments);
        model.addAttribute("commonObjects", COMMON_HIKVISION_OBJECTS);
        model.addAttribute("selectedEquipmentId", equipmentId);
        model.addAttribute("selectedObjectType", objectType);

        if (equipmentId != null) {
            Equipment eq = equipmentRepository.findById(equipmentId).orElse(null);
            if (eq != null && EquipmentBrand.HIKVISION.equals(eq.getBrand()) && eq.isActive()) {
                model.addAttribute("equipment", eq);
                if (objectType != null && !objectType.trim().isEmpty()) {
                    List<HikvisionObjectRecord> items = objectSchemaRepository.findByObject(eq, objectType.trim());
                    model.addAttribute("items", items);
                } else {
                    List<HikvisionObjectRecord> items = objectSchemaRepository.findAll(eq);
                    model.addAttribute("items", items);
                }
            } else {
                model.addAttribute("items", Collections.emptyList());
            }
        } else {
            model.addAttribute("items", Collections.emptyList());
        }

        return "hikvision-objects/index";
    }

    @GetMapping("/items")
    public String getItems(@RequestParam("equipmentId") Long equipmentId,
                           @RequestParam(value = "objectType", required = false) String objectType,
                           Model model) {
        Equipment eq = equipmentRepository.findById(equipmentId).orElse(null);
        if (eq == null || !EquipmentBrand.HIKVISION.equals(eq.getBrand()) || !eq.isActive()) {
            model.addAttribute("error", "Equipamento Hikvision não encontrado ou inativo.");
            model.addAttribute("items", Collections.emptyList());
            return "hikvision-objects/fragments/object_list";
        }

        String normalizedType = (objectType != null && !objectType.trim().isEmpty()) ? objectType.trim() : null;
        List<HikvisionObjectRecord> items = (normalizedType != null) ?
                objectSchemaRepository.findByObject(eq, normalizedType) :
                objectSchemaRepository.findAll(eq);

        model.addAttribute("items", items);
        model.addAttribute("equipment", eq);
        model.addAttribute("selectedObjectType", normalizedType);

        return "hikvision-objects/fragments/object_list";
    }

    @PostMapping("/save")
    @ResponseBody
    public ResponseEntity<?> saveObject(@RequestParam("equipmentId") Long equipmentId,
                                        @RequestParam("objectType") String objectType,
                                        @RequestParam(value = "id", required = false) Long id,
                                        @RequestBody String jsonContent) {
        Equipment eq = equipmentRepository.findById(equipmentId).orElse(null);
        if (eq == null || !EquipmentBrand.HIKVISION.equals(eq.getBrand()) || !eq.isActive()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "error", "Equipamento Hikvision inválido ou inativo."));
        }

        if (objectType == null || objectType.trim().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "error", "Tipo de objeto não pode ser vazio."));
        }

        String normalizedType = objectType.trim();
        Map<String, Object> valuesMap;
        try {
            valuesMap = objectMapper.readValue(jsonContent, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "error", "JSON malformado ou inválido: " + e.getMessage()));
        }

        if (id != null) {
            valuesMap.put("id", id);
        }

        try {
            HikvisionObjectRecord saved = objectSchemaRepository.save(eq, normalizedType, valuesMap);
            return ResponseEntity.ok(Map.of("success", true, "id", saved.getId(), "record", saved));
        } catch (Exception e) {
            logger.error("Erro ao salvar objeto {} no equipamento {}: {}", normalizedType, equipmentId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", "Falha ao persistir registro: " + e.getMessage()));
        }
    }

    @DeleteMapping("/delete")
    @ResponseBody
    public ResponseEntity<?> deleteObject(@RequestParam("equipmentId") Long equipmentId,
                                          @RequestParam(value = "objectType", required = false) String objectType,
                                          @RequestParam("id") Long id) {
        Equipment eq = equipmentRepository.findById(equipmentId).orElse(null);
        if (eq == null || !EquipmentBrand.HIKVISION.equals(eq.getBrand()) || !eq.isActive()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "error", "Equipamento inválido."));
        }

        int deleted = objectSchemaRepository.deleteById(eq, id);
        if (deleted > 0) {
            return ResponseEntity.ok(Map.of("success", true, "deletedId", id));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("success", false, "error", "Registro não encontrado para exclusão."));
        }
    }
}
