package com.controlaccess.controllers.controlId;

import com.controlaccess.dto.controlid.ControlIdLoginRequestDTO;
import com.controlaccess.dto.controlid.ControlIdLoginResponseDTO;
import com.controlaccess.dto.controlid.ControlIdRequestDTO;
import com.controlaccess.dto.controlid.ControlIdResponseDTO;
import com.controlaccess.dto.controlid.ControlIdSystemInfoDTO;
import com.controlaccess.dto.controlid.ControlIdActionRequestDTO;
import com.controlaccess.models.Equipment;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.controlId.ControlIdSessionManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.Collections;
import java.util.List;
import com.controlaccess.repositories.controlId.UserSchemaRepository;
import com.controlaccess.repositories.controlId.GroupSchemaRepository;
import com.controlaccess.repositories.controlId.UserGroupSchemaRepository;
import com.controlaccess.repositories.controlId.AccessRuleSchemaRepository;
import com.controlaccess.repositories.controlId.GroupAccessRuleSchemaRepository;
import com.controlaccess.repositories.controlId.TimeZoneSchemaRepository;
import com.controlaccess.repositories.controlId.TimeSpanSchemaRepository;
import com.controlaccess.repositories.controlId.AccessRuleTimeZoneSchemaRepository;
import com.controlaccess.models.controlId.User;
import com.controlaccess.models.controlId.Group;
import com.controlaccess.models.controlId.UserGroup;
import com.controlaccess.models.controlId.AccessRule;
import com.controlaccess.models.controlId.GroupAccessRule;
import com.controlaccess.models.controlId.TimeZone;
import com.controlaccess.models.controlId.TimeSpan;
import com.controlaccess.models.controlId.AccessRuleTimeZone;
import com.controlaccess.repositories.controlId.ControlIdObjectSchemaRepository;
import com.controlaccess.models.controlId.ControlIdObjectRecord;
import com.controlaccess.services.controlId.ControlIdObjectSyncHelper;
import com.controlaccess.services.controlId.ControlIdReportService;
import com.controlaccess.dto.controlid.ControlIdReportRequestDTO;
import com.controlaccess.services.EquipmentStateService;
import com.controlaccess.services.controlId.ControlIdAuthorizationEventService;
import com.fasterxml.jackson.databind.ObjectMapper;


@RestController
@RequestMapping("/equipment/{id}")
public class ControlIdSimulationController {

    private final EquipmentService equipmentService;
    private final SimulationEngineService simulationEngineService;
    private final EquipmentStateService equipmentStateService;
    private final UserSchemaRepository userSchemaRepository;
    private final GroupSchemaRepository groupSchemaRepository;
    private final UserGroupSchemaRepository userGroupSchemaRepository;
    private final AccessRuleSchemaRepository accessRuleSchemaRepository;
    private final GroupAccessRuleSchemaRepository groupAccessRuleSchemaRepository;
    private final TimeZoneSchemaRepository timeZoneSchemaRepository;
    private final TimeSpanSchemaRepository timeSpanSchemaRepository;
    private final AccessRuleTimeZoneSchemaRepository accessRuleTimeZoneSchemaRepository;
    private final ControlIdObjectSchemaRepository objectSchemaRepository;
    private final ControlIdSessionManager sessionManager;
    private final ControlIdObjectSyncHelper objectSyncHelper;
    private final ControlIdReportService reportService;
    private final ControlIdAuthorizationEventService authorizationEventService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ControlIdSimulationController(EquipmentService equipmentService,
                                         SimulationEngineService simulationEngineService,
                                         EquipmentStateService equipmentStateService,
                                         UserSchemaRepository userSchemaRepository,
                                         GroupSchemaRepository groupSchemaRepository,
                                         UserGroupSchemaRepository userGroupSchemaRepository,
                                         AccessRuleSchemaRepository accessRuleSchemaRepository,
                                         GroupAccessRuleSchemaRepository groupAccessRuleSchemaRepository,
                                         TimeZoneSchemaRepository timeZoneSchemaRepository,
                                         TimeSpanSchemaRepository timeSpanSchemaRepository,
                                         AccessRuleTimeZoneSchemaRepository accessRuleTimeZoneSchemaRepository,
                                         ControlIdObjectSchemaRepository objectSchemaRepository,
                                         ControlIdSessionManager sessionManager,
                                         ControlIdObjectSyncHelper objectSyncHelper,
                                         ControlIdReportService reportService,
                                         @org.springframework.beans.factory.annotation.Autowired(required = false) ControlIdAuthorizationEventService authorizationEventService) {
        this.equipmentService = equipmentService;
        this.simulationEngineService = simulationEngineService;
        this.equipmentStateService = equipmentStateService;
        this.userSchemaRepository = userSchemaRepository;
        this.groupSchemaRepository = groupSchemaRepository;
        this.userGroupSchemaRepository = userGroupSchemaRepository;
        this.accessRuleSchemaRepository = accessRuleSchemaRepository;
        this.groupAccessRuleSchemaRepository = groupAccessRuleSchemaRepository;
        this.timeZoneSchemaRepository = timeZoneSchemaRepository;
        this.timeSpanSchemaRepository = timeSpanSchemaRepository;
        this.accessRuleTimeZoneSchemaRepository = accessRuleTimeZoneSchemaRepository;
        this.objectSchemaRepository = objectSchemaRepository;
        this.sessionManager = sessionManager;
        this.objectSyncHelper = objectSyncHelper;
        this.reportService = reportService;
        this.authorizationEventService = authorizationEventService;
    }

    private ResponseEntity<?> validateEquipment(Long id) {
        Equipment equipment = equipmentService.findById(id);
        if (equipment == null || !com.controlaccess.models.EquipmentBrand.CONTROL_ID.equals(equipment.getBrand())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        if (!simulationEngineService.isRunning(id)) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        return null;
    }

    @PostMapping("/login.fcgi")
    public ResponseEntity<?> login(@PathVariable Long id, @Valid @RequestBody ControlIdLoginRequestDTO request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        Equipment equipment = equipmentService.findById(id);
        String configuredLogin = com.controlaccess.util.EquipmentConfigHelper.getLogin(equipment.getConfiguration());
        String configuredPassword = com.controlaccess.util.EquipmentConfigHelper.getPassword(equipment.getConfiguration());

        String expectedLogin = (configuredLogin != null && !configuredLogin.trim().isEmpty()) ? configuredLogin : "admin";
        String expectedPassword = (configuredPassword != null && !configuredPassword.trim().isEmpty()) ? configuredPassword : "admin";

        if (request == null || !expectedLogin.equals(request.getLogin()) || !expectedPassword.equals(request.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String session = sessionManager.createSession(id);
        return ResponseEntity.ok(ControlIdLoginResponseDTO.builder().session(session).build());
    }

    @PostMapping("/logout.fcgi")
    public ResponseEntity<?> logout(@PathVariable Long id, @RequestParam(value = "session", required = false) String session) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        if (sessionManager.invalidateSession(session, id)) {
            return ResponseEntity.ok(Collections.emptyMap());
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    @GetMapping("/system/info.fcgi")
    public ResponseEntity<?> systemInfo(@PathVariable Long id) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        ControlIdSystemInfoDTO response = ControlIdSystemInfoDTO.builder()
                .system_information(ControlIdSystemInfoDTO.SystemInformation.builder()
                        .device_name("Simulator Control iD")
                        .mac("00:11:22:33:44:55")
                        .firmware_version("3.0.0")
                        .build())
                .build();
        return ResponseEntity.ok(response);
    }

    @PostMapping("/create_objects.fcgi")
    public ResponseEntity<?> createObjects(@PathVariable Long id, @Valid @RequestBody ControlIdRequestDTO request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        if (request.getValues() == null || request.getValues().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(java.util.Map.of("error", "validation_failed", "message", "Missing/invalid mandatory parameters: [values]"));
        }

        Equipment eq = equipmentService.findById(id);
        java.util.List<Long> generatedIds = new java.util.ArrayList<>();
        String objectType = request.getObject();

        for (java.util.Map<String, Object> map : request.getValues()) {
            ControlIdObjectRecord saved = objectSchemaRepository.save(eq, objectType, map);
            if (saved != null && saved.resolveObjectId() != null) {
                Long effectiveId = saved.resolveObjectId();
                generatedIds.add(effectiveId);
                objectSyncHelper.syncLegacyEntity(eq, objectType, map, effectiveId, saved.getContent());
            } else {
                generatedIds.add(1L);
            }
        }

        if (generatedIds.isEmpty()) {
            generatedIds.add(1L);
        }

        return ResponseEntity.ok(ControlIdResponseDTO.builder().ids(generatedIds).build());
    }

    @PostMapping("/modify_objects.fcgi")
    public ResponseEntity<?> modifyObjects(@PathVariable Long id, @Valid @RequestBody ControlIdRequestDTO request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        Equipment eq = equipmentService.findById(id);
        int changes = 0;
        String objectType = request.getObject();

        if (request.getValues() != null) {
            for (java.util.Map<String, Object> map : request.getValues()) {
                Object objId = map.get("id");
                if (objId != null) {
                    Long recordId = Long.valueOf(objId.toString());
                    changes += objectSchemaRepository.updateContent(eq, recordId, objectType, map);
                    objectSyncHelper.syncLegacyEntity(eq, objectType, map, recordId, null);
                } else if (request.getWhere() != null) {
                    // Update matching where
                    java.util.List<java.util.Map<String, Object>> matching = objectSchemaRepository.findWithFilter(eq, objectType, request.getWhere());
                    for (java.util.Map<String, Object> item : matching) {
                        Object mId = item.get("id");
                        if (mId != null) {
                            Long recordId = Long.valueOf(mId.toString());
                            changes += objectSchemaRepository.updateContent(eq, recordId, objectType, map);
                            objectSyncHelper.syncLegacyEntity(eq, objectType, map, recordId, null);
                        }
                    }
                }
            }
        } else if (request.getWhere() != null) {
            changes = 1;
        } else {
            changes = 1;
        }

        return ResponseEntity.ok(ControlIdResponseDTO.builder().changes(changes).build());
    }

    @PostMapping("/destroy_objects.fcgi")
    public ResponseEntity<?> destroyObjects(@PathVariable Long id, @RequestBody(required = false) ControlIdRequestDTO request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        if (request == null || request.getObject() == null || request.getObject().trim().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(java.util.Map.of("error", "validation_failed", "message", "Missing/invalid mandatory parameters: [object]"));
        }

        Equipment eq = equipmentService.findById(id);
        String objectType = request.getObject();

        java.util.List<java.util.Map<String, Object>> matching = objectSchemaRepository.findWithFilter(eq, objectType, request.getWhere());
        int changes = objectSchemaRepository.deleteByObjectAndFilter(eq, objectType, request.getWhere());
        for (java.util.Map<String, Object> item : matching) {
            Object idVal = item.get("id");
            if (idVal != null) {
                Long recordId = Long.valueOf(idVal.toString());
                objectSyncHelper.syncLegacyDelete(eq, objectType, recordId);
            }
        }

        return ResponseEntity.ok(ControlIdResponseDTO.builder().changes(changes).build());
    }

    @PostMapping("/load_objects.fcgi")
    public ResponseEntity<?> loadObjects(@PathVariable Long id, @Valid @RequestBody ControlIdRequestDTO request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        Equipment eq = equipmentService.findById(id);
        String objectType = request.getObject();

        java.util.List<java.util.Map<String, Object>> items = objectSchemaRepository.findWithFilter(eq, objectType, request.getWhere());
        List<Object> mapped = new java.util.ArrayList<>(items);

        ControlIdResponseDTO response;
        if ("users".equals(objectType)) {
            response = ControlIdResponseDTO.builder().users(mapped).build();
        } else if ("groups".equals(objectType)) {
            response = ControlIdResponseDTO.builder().groups(mapped).build();
        } else if ("user_groups".equals(objectType)) {
            response = ControlIdResponseDTO.builder().user_groups(mapped).build();
        } else if ("access_rules".equals(objectType)) {
            response = ControlIdResponseDTO.builder().access_rules(mapped).build();
        } else if ("group_access_rules".equals(objectType)) {
            response = ControlIdResponseDTO.builder().group_access_rules(mapped).build();
        } else if ("time_zones".equals(objectType)) {
            response = ControlIdResponseDTO.builder().time_zones(mapped).build();
        } else if ("time_spans".equals(objectType)) {
            response = ControlIdResponseDTO.builder().time_spans(mapped).build();
        } else if ("access_rule_time_zones".equals(objectType)) {
            response = ControlIdResponseDTO.builder().access_rule_time_zones(mapped).build();
        } else {
            // Qualquer outro objeto oficial da Control iD (cards, holidays, access_logs, etc.)
            response = ControlIdResponseDTO.builder().build();
            response.setDynamicProperty(objectType, mapped);
        }

        return ResponseEntity.ok(response);
    }

    private java.util.Map<String, String> parseActionParameters(String paramStr) {
        java.util.Map<String, String> result = new java.util.HashMap<>();
        if (paramStr == null || paramStr.isBlank()) {
            return result;
        }
        String[] pairs = paramStr.split(",");
        for (String pair : pairs) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                result.put(kv[0].trim().toLowerCase(), kv[1].trim());
            } else if (kv.length == 1 && !kv[0].isBlank()) {
                result.put(kv[0].trim().toLowerCase(), "");
            }
        }
        return result;
    }

    @PostMapping("/execute_actions.fcgi")
    public ResponseEntity<?> executeActions(@PathVariable Long id, @Valid @RequestBody ControlIdActionRequestDTO request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        if (request == null || request.getActions() == null || request.getActions().isEmpty()) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", "actions cannot be empty or null", "code", 400));
        }

        for (ControlIdActionRequestDTO.ActionItem item : request.getActions()) {
            String action = item.getAction() != null ? item.getAction().toLowerCase().trim() : "";
            java.util.Map<String, String> params = parseActionParameters(item.getParametersAsString());

            switch (action) {
                case "door":
                    int doorId = 1;
                    if (params.containsKey("door")) {
                        try {
                            doorId = Integer.parseInt(params.get("door"));
                        } catch (NumberFormatException ignored) {}
                    }
                    equipmentStateService.setDoorState(id, doorId, true);
                    break;

                case "sec_box":
                    long secBoxId = 0L;
                    if (params.containsKey("id")) {
                        try {
                            secBoxId = Long.parseLong(params.get("id"));
                        } catch (NumberFormatException ignored) {}
                    }
                    equipmentStateService.setSecBoxState(id, secBoxId, true);
                    break;

                case "catra":
                    if (params.containsKey("allow")) {
                        equipmentStateService.setTurnstileDirection(id, params.get("allow"));
                    }
                    if (params.containsKey("relay")) {
                        try {
                            int relay = Integer.parseInt(params.get("relay"));
                            equipmentStateService.setRelayState(id, relay, true);
                        } catch (NumberFormatException ignored) {}
                    }
                    break;

                case "open_collector":
                    equipmentStateService.setCollectorOpen(id, true);
                    break;

                default:
                    return ResponseEntity.badRequest().body(java.util.Map.of("error", "Unknown action: " + item.getAction(), "code", 400));
            }
        }

        return ResponseEntity.ok(Collections.emptyMap());
    }

    @PostMapping("/remote_user_authorization.fcgi")
    public ResponseEntity<?> remoteUserAuthorization(@PathVariable Long id,
                                                     @RequestBody(required = false) com.controlaccess.dto.controlid.ControlIdRemoteUserAuthorizationDTO request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        if (request == null) {
            request = com.controlaccess.dto.controlid.ControlIdRemoteUserAuthorizationDTO.builder()
                    .event(7)
                    .build();
        } else if (request.getEvent() == null) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", "event cannot be null or invalid", "code", 400));
        }

        try {
            if (authorizationEventService != null) {
                authorizationEventService.triggerAuthorization(id, request);
            }
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", e.getMessage(), "code", 400));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(java.util.Map.of("error", e.getMessage(), "code", 500));
        }
    }

    @RequestMapping(value = "/alarm_status.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> alarmStatus(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("alarms", java.util.List.of()));
    }

    @RequestMapping(value = "/buzzer_buzz.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> buzzerBuzz(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/cancel_remote_enroll.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> cancelRemoteEnroll(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/card_create.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> cardCreate(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/change_idcloud_code.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> changeIdcloudCode(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/change_login.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> changeLogin(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/configure_802_1X.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> configure8021x(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/connection_test.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> connectionTest(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/create_or_modify_objects.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> createOrModifyObjects(@PathVariable Long id, @RequestBody(required = false) ControlIdRequestDTO request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        if (request == null || request.getObject() == null || request.getObject().trim().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(java.util.Map.of("error", "validation_failed", "message", "Missing/invalid mandatory parameters: [object]"));
        }

        if (request.getValues() == null || request.getValues().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(java.util.Map.of("error", "validation_failed", "message", "Missing/invalid mandatory parameters: [values]"));
        }

        Equipment eq = equipmentService.findById(id);
        String objectType = request.getObject();
        int changes = 0;

        for (java.util.Map<String, Object> map : request.getValues()) {
            ControlIdObjectRecord saved = objectSchemaRepository.save(eq, objectType, map);
            if (saved != null) {
                changes++;
                Long effectiveId = saved.resolveObjectId();
                objectSyncHelper.syncLegacyEntity(eq, objectType, map, effectiveId, saved.getContent());
            }
        }

        return ResponseEntity.ok(ControlIdResponseDTO.builder().changes(changes).build());
    }

    @RequestMapping(value = "/delete_admins.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> deleteAdmins(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/device_is_alive.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> deviceIsAlive(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/doors_state.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> doorsState(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return getDoorsStateResponse(id);
    }

    @RequestMapping(value = "/door_state.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> doorState(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return getDoorsStateResponse(id);
    }

    private ResponseEntity<?> getDoorsStateResponse(Long id) {
        com.controlaccess.models.EquipmentState state = equipmentStateService.getState(id);
        java.util.List<java.util.Map<String, Object>> doorsList = state.getDoors().entrySet().stream()
                .sorted(java.util.Map.Entry.comparingByKey())
                .map(e -> java.util.Map.<String, Object>of("id", e.getKey(), "open", e.getValue()))
                .toList();

        java.util.Map<String, Object> responseMap = new java.util.LinkedHashMap<>();
        responseMap.put("doors", doorsList);

        if (!state.getSecBoxes().isEmpty()) {
            java.util.List<java.util.Map<String, Object>> secBoxesList = state.getSecBoxes().entrySet().stream()
                    .sorted(java.util.Map.Entry.comparingByKey())
                    .map(e -> java.util.Map.<String, Object>of("id", e.getKey(), "open", e.getValue()))
                    .toList();
            responseMap.put("sec_boxes", secBoxesList);
        }

        return ResponseEntity.ok(responseMap);
    }

    @RequestMapping(value = "/export_afd.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> exportAfd(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        String serial = String.format("%017d", id);
        String content = "0000000001" + serial + "\r\n";
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.TEXT_PLAIN);
        headers.set(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"AFD" + serial + ".txt\"");
        return new ResponseEntity<>(content, headers, HttpStatus.OK);
    }

    @RequestMapping(value = "/export_audit_logs.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> exportAuditLogs(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        String logs = "[2026-10-12 10:00:00] [API] Session authenticated\r\n";
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.TEXT_PLAIN);
        return new ResponseEntity<>(logs, headers, HttpStatus.OK);
    }

    @RequestMapping(value = "/export_objects.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> exportObjects(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/face_create.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> faceCreate(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/face_template_destroy.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> faceTemplateDestroy(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/face_template_enroll.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> faceTemplateEnroll(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/face_template_extract.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> faceTemplateExtract(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/face_template_extract_list.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> faceTemplateExtractList(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/finalize_sip_call.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> finalizeSipCall(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/fingerprint_create.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> fingerprintCreate(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/get_audio_access_message.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> getAudioAccessMessage(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/get_catra_info.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> getCatraInfo(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/get_configuration.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> getConfiguration(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("general", java.util.Map.of("beep_enabled", "1")));
    }

    @RequestMapping(value = "/get_pjsip_audio_message.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> getPjsipAudioMessage(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/get_sip_status.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> getSipStatus(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/get_vpn_file.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> getVpnFile(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/get_vpn_information.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> getVpnInformation(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/get_vpn_status.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> getVpnStatus(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/gpio_state.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> gpioState(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/has_audio_access_messages.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> hasAudioAccessMessages(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/has_pjsip_audio_message.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> hasPjsipAudioMessage(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/has_vpn_file.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> hasVpnFile(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/idflex_upgrade_enterprise.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> idflexUpgradeEnterprise(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/is_valid_biometry.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> isValidBiometry(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/led_rgb_refresh.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> ledRgbRefresh(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/logo_change.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> logoChange(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/logo_destroy.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> logoDestroy(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/logo.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> logo(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/make_sip_call.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> makeSipCall(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/message_to_screen.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> messageToScreen(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/new_biometric_image.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> newBiometricImage(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/new_biometric_template.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> newBiometricTemplate(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/new_card.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> newCard(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/new_qrcode.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> newQrcode(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/new_rex_log.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> newRexLog(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/new_uhf_tag.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> newUhfTag(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/new_user_id_and_password.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> newUserIdAndPassword(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/new_user_identified.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> newUserIdentified(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/nslookup_test.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> nslookupTest(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/password_create.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> passwordCreate(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/pin_create.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> pinCreate(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/ping_test.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> pingTest(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/reboot.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> reboot(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/reboot_recovery.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> rebootRecovery(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/remote_enroll.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> remoteEnroll(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/remote_led_control.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> remoteLedControl(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }


    @RequestMapping(value = "/remove_custom_video.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> removeCustomVideo(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/report_generate.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> reportGenerate(@PathVariable Long id, @RequestBody(required = false) ControlIdReportRequestDTO request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;

        if (request == null || request.getObject() == null || request.getObject().trim().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(java.util.Map.of("error", "validation_failed", "message", "Missing/invalid mandatory parameters: [object]"));
        }

        Equipment eq = equipmentService.findById(id);
        String report = reportService.generateReport(eq, request);

        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.TEXT_PLAIN);
        if (request.getFile_name() != null && !request.getFile_name().trim().isEmpty()) {
            headers.set(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + request.getFile_name().trim() + "\"");
        }

        return new ResponseEntity<>(report, headers, HttpStatus.OK);
    }

    @RequestMapping(value = "/reset_to_factory_default.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> resetToFactoryDefault(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/save_screenshot.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> saveScreenshot(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/send_video.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> sendVideo(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/session_is_valid.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> sessionIsValid(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("session_is_valid", true));
    }

    @RequestMapping(value = "/set_audio_access_message.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> setAudioAccessMessage(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/set_configuration.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> setConfiguration(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/set_custom_video.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> setCustomVideo(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/set_network_interlock.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> setNetworkInterlock(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/set_osdp_installation_mode.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> setOsdpInstallationMode(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/set_pjsip_audio_message.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> setPjsipAudioMessage(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/set_system_network.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> setSystemNetwork(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/set_system_time.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> setSystemTime(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/set_vpn_file.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> setVpnFile(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/set_vpn_information.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> setVpnInformation(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/ssl_certificate_change.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> sslCertificateChange(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/system_information.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> systemInformation(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("system_information", java.util.Map.of("device_name", "Simulator", "version", "3.0")));
    }

    @RequestMapping(value = "/template_create.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> templateCreate(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/template_sync_end.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> templateSyncEnd(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/template_sync_init.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> templateSyncInit(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/upgrade_fifteen_thousand_face_templates.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> upgradeFifteenThousandFaceTemplates(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/upgrade_fifty_thousand_face_templates.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> upgradeFiftyThousandFaceTemplates(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/upgrade_hundred_thousand_face_templates.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> upgradeHundredThousandFaceTemplates(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/upgrade_ten_thousand_face_templates.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> upgradeTenThousandFaceTemplates(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/upgrade_thirty_thousand_face_templates.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> upgradeThirtyThousandFaceTemplates(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/user_destroy_image.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> userDestroyImage(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/user_get_image.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> userGetImage(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/user_get_image_list.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> userGetImageList(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/user_hash_password.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> userHashPassword(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }

    @RequestMapping(value = "/user_list_images.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> userListImages(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("data", java.util.List.of()));
    }

    @RequestMapping(value = "/user_set_image.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> userSetImage(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/user_set_image_list.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> userSetImageList(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true, "changes", 1));
    }

    @RequestMapping(value = "/user_test_image.fcgi", method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> userTestImage(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, Object> request) {
        ResponseEntity<?> validation = validateEquipment(id);
        if (validation != null) return validation;
        return ResponseEntity.ok(java.util.Map.of("success", true));
    }
}
