package com.controlaccess.controllers.hikvision;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.hikvision.HikvisionPerson;
import com.controlaccess.models.AccessLog;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionPersonRepository;
import com.controlaccess.repositories.AccessLogRepository;
import com.controlaccess.services.SimulationEngineService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/equipment/hikvision/{id}/api")
public class HikvisionSimulationController {

    private final EquipmentRepository equipmentRepository;
    private final SimulationEngineService simulationEngineService;
    private final HikvisionPersonRepository personRepository;
    private final AccessLogRepository accessLogRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public HikvisionSimulationController(EquipmentRepository equipmentRepository,
                                         SimulationEngineService simulationEngineService,
                                         HikvisionPersonRepository personRepository,
                                         AccessLogRepository accessLogRepository) {
        this.equipmentRepository = equipmentRepository;
        this.simulationEngineService = simulationEngineService;
        this.personRepository = personRepository;
        this.accessLogRepository = accessLogRepository;
    }

    private ResponseEntity<?> validateEquipment(Long id) {
        Equipment equipment = equipmentRepository.findById(id).orElse(null);
        if (equipment == null || !EquipmentBrand.HIKVISION.equals(equipment.getBrand())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        if (!simulationEngineService.isRunning(id)) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        return null;
    }

    private Map<String, Object> createSuccessResponse(Object data) {
        Map<String, Object> res = new HashMap<>();
        res.put("code", "0");
        res.put("msg", "Success");
        if (data != null) {
            res.put("data", data);
        } else {
            res.put("data", "");
        }
        return res;
    }

    private ResponseEntity<?> createErrorResponse(String code, String msg) {
        Map<String, Object> res = new HashMap<>();
        res.put("code", code);
        res.put("msg", msg);
        res.put("data", "");
        return ResponseEntity.ok(res);
    }

    @PostMapping("/resource/v1/person/single/add")
    public ResponseEntity<?> addPerson(@PathVariable Long id, @RequestBody JsonNode request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        if (!request.has("personCode") || request.get("personCode").asText().isEmpty()) {
            return createErrorResponse("10001", "Parameter Error: missing personCode");
        }
        if (!request.has("personName") || request.get("personName").asText().isEmpty()) {
            return createErrorResponse("10001", "Parameter Error: missing personName");
        }

        Equipment eq = equipmentRepository.findById(id).orElse(null);

        HikvisionPerson person = new HikvisionPerson();
        person.setEquipment(eq);
        person.setName(request.get("personName").asText());
        person.setDocument(request.get("personCode").asText());
        person.setApiPayload(request.toString());
        personRepository.save(person);

        return ResponseEntity.ok(createSuccessResponse(null));
    }

    @PostMapping("/resource/v1/person/single/update")
    public ResponseEntity<?> updatePerson(@PathVariable Long id, @RequestBody JsonNode request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        if (!request.has("personCode") || request.get("personCode").asText().isEmpty()) {
            return createErrorResponse("10001", "Parameter Error: missing personCode");
        }

        String doc = request.get("personCode").asText();
        Optional<HikvisionPerson> optPerson = personRepository.findByEquipmentIdAndDocument(id, doc);
        if (optPerson.isPresent()) {
            HikvisionPerson person = optPerson.get();
            if (request.has("personName") && !request.get("personName").asText().isEmpty()) {
                person.setName(request.get("personName").asText());
            }
            person.setApiPayload(request.toString());
            personRepository.save(person);
        }
        return ResponseEntity.ok(createSuccessResponse(null));
    }

    @PostMapping("/resource/v1/person/single/delete")
    public ResponseEntity<?> deletePerson(@PathVariable Long id, @RequestBody JsonNode request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        if (!request.has("personCode") || request.get("personCode").asText().isEmpty()) {
            return createErrorResponse("10001", "Parameter Error: missing personCode");
        }

        String doc = request.get("personCode").asText();
        personRepository.findByEquipmentIdAndDocument(id, doc).ifPresent(personRepository::delete);
        
        return ResponseEntity.ok(createSuccessResponse(null));
    }

    @PostMapping("/acs/v1/door/events")
    public ResponseEntity<?> doorEvents(@PathVariable Long id, @RequestBody JsonNode request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        int pageNo = request.has("pageNo") ? request.get("pageNo").asInt() : 1;
        int pageSize = request.has("pageSize") ? request.get("pageSize").asInt() : 10;

        List<AccessLog> logs = accessLogRepository.findAll();
        List<Map<String, Object>> eventList = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

        int matchCount = 0;
        for (AccessLog log : logs) {
            if (log.getEquipment().getId().equals(id)) {
                matchCount++;
                if (matchCount > (pageNo - 1) * pageSize && matchCount <= pageNo * pageSize) {
                    Map<String, Object> event = new HashMap<>();
                    event.put("eventId", UUID.randomUUID().toString().replace("-", ""));
                    event.put("eventType", "197151"); // Access Granted
                    event.put("eventTime", log.getTimestamp().atOffset(java.time.ZoneOffset.UTC).format(formatter));
                    event.put("personId", "1");
                    event.put("personName", log.getPersonName());
                    event.put("doorName", log.getEquipment().getName());
                    event.put("doorIndexCode", log.getEquipment().getId().toString());
                    eventList.add(event);
                }
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("total", matchCount);
        data.put("pageNo", pageNo);
        data.put("pageSize", pageSize);
        data.put("list", eventList);

        return ResponseEntity.ok(createSuccessResponse(data));
    }
}
