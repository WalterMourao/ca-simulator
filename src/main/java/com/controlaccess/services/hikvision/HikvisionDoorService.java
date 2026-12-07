package com.controlaccess.services.hikvision;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.hikvision.HikvisionDoorState;
import com.controlaccess.models.hikvision.HikvisionObjectRecord;
import com.controlaccess.repositories.hikvision.HikvisionObjectSchemaRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.controlaccess.dto.hikvision.HikvisionEventNotificationAlertDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class HikvisionDoorService {

    private static final Logger logger = LoggerFactory.getLogger(HikvisionDoorService.class);
    private static final String OBJECT_TYPE_DOOR = "door";
    private static final String OBJECT_TYPE_SUBSCRIPTION = "subscription";

    private final HikvisionObjectSchemaRepository objectSchemaRepository;
    private final ObjectMapper objectMapper;
    private final HikvisionAlarmListeningService alarmListeningService;

    public HikvisionDoorService(HikvisionObjectSchemaRepository objectSchemaRepository,
                                ObjectMapper objectMapper) {
        this(objectSchemaRepository, objectMapper, null);
    }

    @Autowired
    public HikvisionDoorService(HikvisionObjectSchemaRepository objectSchemaRepository,
                                ObjectMapper objectMapper,
                                @Autowired(required = false) HikvisionAlarmListeningService alarmListeningService) {
        this.objectSchemaRepository = objectSchemaRepository;
        this.objectMapper = objectMapper;
        this.alarmListeningService = alarmListeningService;
    }

    /**
     * Retorna a lista de estados das portas para o equipamento.
     * Caso nenhuma porta exista na memória, inicializa a porta 1 no estado padrão normal (1 - sleepy).
     */
    public List<HikvisionDoorState> getDoorStates(Equipment equipment) {
        List<HikvisionObjectRecord> records = objectSchemaRepository.findByObject(equipment, OBJECT_TYPE_DOOR);
        if (records.isEmpty()) {
            // Inicialização padrão da porta 1 (sleepy / normal)
            HikvisionDoorState defaultDoor = HikvisionDoorState.builder()
                    .doorId(1)
                    .doorName("Door 1")
                    .status(1) // 1: sleepy
                    .lastCommand("close")
                    .updatedAt(LocalDateTime.now())
                    .build();
            saveDoorState(equipment, defaultDoor);
            return Collections.singletonList(defaultDoor);
        }

        List<HikvisionDoorState> result = new ArrayList<>();
        for (HikvisionObjectRecord record : records) {
            try {
                HikvisionDoorState state = objectMapper.readValue(record.getContent(), HikvisionDoorState.class);
                result.add(state);
            } catch (Exception e) {
                logger.warn("Erro ao desserializar HikvisionDoorState: {}", e.getMessage());
            }
        }
        result.sort(Comparator.comparing(HikvisionDoorState::getDoorId));
        return result;
    }

    public Optional<HikvisionDoorState> getDoorState(Equipment equipment, Integer doorId) {
        List<HikvisionDoorState> states = getDoorStates(equipment);
        return states.stream().filter(s -> Objects.equals(s.getDoorId(), doorId)).findFirst();
    }

    public HikvisionDoorState saveDoorState(Equipment equipment, HikvisionDoorState doorState) {
        doorState.setUpdatedAt(LocalDateTime.now());
        Map<String, Object> map = objectMapper.convertValue(doorState, new TypeReference<Map<String, Object>>() {});
        map.put("id", doorState.getDoorId());
        objectSchemaRepository.save(equipment, OBJECT_TYPE_DOOR, map);
        return doorState;
    }

    /**
     * Aplica comando de controle remoto a uma porta ou a todas (se doorId == 65535).
     * @param cmd: "open", "close", "alwaysOpen", "alwaysClose"
     */
    public boolean executeRemoteControl(Equipment equipment, Integer doorId, String cmd) {
        if (cmd == null || cmd.trim().isEmpty()) {
            return false;
        }

        String normalizedCmd = cmd.trim();
        int newStatus;
        switch (normalizedCmd) {
            case "open":
                newStatus = 4; // open or closed
                break;
            case "close":
                newStatus = 1; // normal / sleepy
                break;
            case "alwaysOpen":
                newStatus = 2; // remain open
                break;
            case "alwaysClose":
                newStatus = 3; // remain closed
                break;
            default:
                return false;
        }

        if (doorId != null && doorId == 65535) {
            // Aplicar a todas as portas
            List<HikvisionDoorState> allDoors = getDoorStates(equipment);
            for (HikvisionDoorState door : allDoors) {
                door.setStatus(newStatus);
                door.setLastCommand(normalizedCmd);
                saveDoorState(equipment, door);
            }
            return true;
        }

        List<HikvisionDoorState> allDoors = getDoorStates(equipment);
        HikvisionDoorState targetDoor = allDoors.stream()
                .filter(d -> Objects.equals(d.getDoorId(), doorId))
                .findFirst()
                .orElse(null);

        if (targetDoor == null) {
            targetDoor = HikvisionDoorState.builder()
                    .doorId(doorId)
                    .doorName("Door " + doorId)
                    .build();
        }

        targetDoor.setStatus(newStatus);
        targetDoor.setLastCommand(normalizedCmd);
        saveDoorState(equipment, targetDoor);

        if (alarmListeningService != null) {
            try {
                HikvisionEventNotificationAlertDTO alert = HikvisionEventNotificationAlertDTO.builder()
                        .eventNotificationAlert(HikvisionEventNotificationAlertDTO.EventNotificationAlertData.builder()
                                .channelID(String.valueOf(doorId != null ? doorId : 1))
                                .dateTime(LocalDateTime.now().toString())
                                .activePostCount(1)
                                .eventType("AccessControllerEvent")
                                .eventState("active")
                                .eventDescription("Remote Control Door " + normalizedCmd)
                                .devIndex(String.valueOf(equipment.getId()))
                                .channelName(targetDoor.getDoorName())
                                .accessControllerEvent(HikvisionEventNotificationAlertDTO.AccessControllerEventData.builder()
                                        .deviceName(targetDoor.getDoorName())
                                        .majorEventType(1)
                                        .subEventType(75) // Door action event
                                        .build())
                                .build())
                        .build();
                alarmListeningService.dispatchAccessEvent(equipment, alert);
            } catch (Exception ignored) {}
        }

        return true;
    }

    /**
     * Obtém vetor numérico dos status das portas (para JSON_AcsWorkStatus).
     */
    public List<Integer> getDoorStatusVector(Equipment equipment) {
        List<HikvisionDoorState> doors = getDoorStates(equipment);
        List<Integer> vector = new ArrayList<>();
        for (HikvisionDoorState door : doors) {
            vector.add(door.getStatus() != null ? door.getStatus() : 1);
        }
        return vector;
    }

    /**
     * Cria ou atualiza subscrição de eventos na memória do equipamento.
     */
    public Long createOrUpdateSubscription(Equipment equipment, String eventMode, String defenceMode) {
        List<HikvisionObjectRecord> existing = objectSchemaRepository.findByObject(equipment, OBJECT_TYPE_SUBSCRIPTION);
        long newId = 1001L;
        if (!existing.isEmpty()) {
            newId = existing.stream().mapToLong(r -> r.getId() != null ? r.getId() : 1000L).max().orElse(1000L) + 1;
        }

        Map<String, Object> subMap = new LinkedHashMap<>();
        subMap.put("id", newId);
        subMap.put("eventMode", eventMode != null ? eventMode : "all");
        subMap.put("defenceMode", defenceMode != null ? defenceMode : "all");
        subMap.put("status", "success");
        subMap.put("createdAt", LocalDateTime.now().toString());

        objectSchemaRepository.save(equipment, OBJECT_TYPE_SUBSCRIPTION, subMap);
        return newId;
    }

    public boolean hasSubscription(Equipment equipment, Long subId) {
        return objectSchemaRepository.findByIdAndObject(equipment, subId, OBJECT_TYPE_SUBSCRIPTION).isPresent();
    }

    public boolean removeSubscription(Equipment equipment, Long subId) {
        Optional<HikvisionObjectRecord> opt = objectSchemaRepository.findByIdAndObject(equipment, subId, OBJECT_TYPE_SUBSCRIPTION);
        if (opt.isPresent()) {
            objectSchemaRepository.deleteById(equipment, subId);
            return true;
        }
        return false;
    }
}
