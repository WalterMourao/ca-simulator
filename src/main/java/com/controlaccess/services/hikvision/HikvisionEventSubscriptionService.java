package com.controlaccess.services.hikvision;

import com.controlaccess.dto.hikvision.HikvisionEventNotificationAlertDTO;
import com.controlaccess.dto.hikvision.HikvisionSubscribeDevEventDTO;
import com.controlaccess.dto.hikvision.HikvisionSubscribeDeviceMgmtRspDTO;
import com.controlaccess.models.hikvision.HikvisionSubscriptionSession;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class HikvisionEventSubscriptionService {

    private static final Logger logger = LoggerFactory.getLogger(HikvisionEventSubscriptionService.class);
    public static final String BOUNDARY = "boundary";

    private final ObjectMapper objectMapper;
    private final Map<Long, HikvisionSubscriptionSession> activeSessions = new ConcurrentHashMap<>();
    private final Map<Long, Map<String, String>> granularDevicesBySubId = new ConcurrentHashMap<>();

    public HikvisionEventSubscriptionService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String formatMultipartChunk(String jsonContent) {
        return "--" + BOUNDARY + "\r\n" +
                "Content-Type: application/json; charset=\"UTF-8\"\r\n" +
                "Content-Length: " + jsonContent.getBytes(StandardCharsets.UTF_8).length + "\r\n\r\n" +
                jsonContent + "\r\n";
    }

    public ResponseBodyEmitter createStreamingSession(Long equipmentId, Long subId, String devIndex,
                                                      String eventMode, String defenceMode) {
        ResponseBodyEmitter emitter = new ResponseBodyEmitter(-1L);

        HikvisionSubscriptionSession session = HikvisionSubscriptionSession.builder()
                .subscriptionId(subId)
                .equipmentId(equipmentId)
                .devIndex(devIndex != null ? devIndex : String.valueOf(equipmentId))
                .eventMode(eventMode != null ? eventMode : "all")
                .defenceMode(defenceMode != null ? defenceMode : "all")
                .emitter(emitter)
                .createdAt(LocalDateTime.now())
                .build();

        emitter.onCompletion(() -> closeSession(subId));
        emitter.onTimeout(() -> closeSession(subId));
        emitter.onError(ex -> closeSession(subId));

        activeSessions.put(subId, session);

        // Enviar o primeiro bloco com SubscribeDeviceMgmtRsp
        try {
            HikvisionSubscribeDeviceMgmtRspDTO rsp = HikvisionSubscribeDeviceMgmtRspDTO.builder()
                    .subscribeDeviceMgmtRsp(HikvisionSubscribeDeviceMgmtRspDTO.SubscribeDeviceMgmtRspData.builder()
                            .id(subId)
                            .build())
                    .build();
            String initialChunk = formatMultipartChunk(objectMapper.writeValueAsString(rsp));
            session.sendChunk(initialChunk);
        } catch (Exception e) {
            logger.warn("Erro ao emitir primeiro bloco da subscrição {}: {}", subId, e.getMessage());
            closeSession(subId);
        }

        return emitter;
    }

    public boolean isSessionActive(Long subId) {
        HikvisionSubscriptionSession session = activeSessions.get(subId);
        return session != null && session.isActive();
    }

    public Optional<HikvisionSubscriptionSession> getSession(Long subId) {
        return Optional.ofNullable(activeSessions.get(subId));
    }

    public void closeSession(Long subId) {
        HikvisionSubscriptionSession session = activeSessions.remove(subId);
        if (session != null) {
            session.close();
            logger.info("Subscrição {} encerrada.", subId);
        }
        granularDevicesBySubId.remove(subId);
    }

    @Scheduled(fixedRate = 10000)
    public void sendPeriodicHeartbeats() {
        if (activeSessions.isEmpty()) {
            return;
        }

        String now = DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.now());
        HikvisionEventNotificationAlertDTO hb = HikvisionEventNotificationAlertDTO.builder()
                .eventNotificationAlert(HikvisionEventNotificationAlertDTO.EventNotificationAlertData.builder()
                        .dataTime(now)
                        .dateTime(now)
                        .activePostCount(1)
                        .eventType("heartBeat")
                        .eventState("active")
                        .eventDescription("Heart Beat")
                        .build())
                .build();

        String chunk;
        try {
            chunk = formatMultipartChunk(objectMapper.writeValueAsString(hb));
        } catch (Exception e) {
            return;
        }

        List<Long> toRemove = new ArrayList<>();
        for (Map.Entry<Long, HikvisionSubscriptionSession> entry : activeSessions.entrySet()) {
            HikvisionSubscriptionSession session = entry.getValue();
            if (!session.sendChunk(chunk)) {
                toRemove.add(entry.getKey());
            }
        }

        for (Long id : toRemove) {
            closeSession(id);
        }
    }

    public void broadcastAlert(Long equipmentId, HikvisionEventNotificationAlertDTO alert) {
        if (activeSessions.isEmpty()) {
            return;
        }

        String chunk;
        try {
            chunk = formatMultipartChunk(objectMapper.writeValueAsString(alert));
        } catch (Exception e) {
            logger.warn("Erro ao serializar alerta: {}", e.getMessage());
            return;
        }

        List<Long> toRemove = new ArrayList<>();
        for (Map.Entry<Long, HikvisionSubscriptionSession> entry : activeSessions.entrySet()) {
            HikvisionSubscriptionSession session = entry.getValue();
            if (session.getEquipmentId().equals(equipmentId)) {
                // Verificar filtro se granular
                if ("all".equalsIgnoreCase(session.getEventMode()) ||
                        session.getSubscribedDevIndices().isEmpty() ||
                        session.getSubscribedDevIndices().contains(alert.getEventNotificationAlert().getDevIndex())) {
                    if (!session.sendChunk(chunk)) {
                        toRemove.add(entry.getKey());
                    }
                }
            }
        }

        for (Long id : toRemove) {
            closeSession(id);
        }
    }

    public void publishAccessEvent(Long equipmentId, String devIndex, String doorName,
                                   Integer majorType, Integer subType, String cardNo, String employeeNo) {
        String now = DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.now());
        HikvisionEventNotificationAlertDTO alert = HikvisionEventNotificationAlertDTO.builder()
                .eventNotificationAlert(HikvisionEventNotificationAlertDTO.EventNotificationAlertData.builder()
                        .channelID("1")
                        .dateTime(now)
                        .activePostCount(1)
                        .eventType("AccessControllerEvent")
                        .eventState("active")
                        .eventDescription("Access Controller Event")
                        .devIndex(devIndex != null ? devIndex : String.valueOf(equipmentId))
                        .channelName(doorName != null ? doorName : "Door 1")
                        .accessControllerEvent(HikvisionEventNotificationAlertDTO.AccessControllerEventData.builder()
                                .deviceName(doorName != null ? doorName : "Door 1")
                                .majorEventType(majorType != null ? majorType : 1)
                                .subEventType(subType != null ? subType : 75)
                                .cardNo(cardNo)
                                .employeeNoString(employeeNo)
                                .build())
                        .build())
                .build();
        broadcastAlert(equipmentId, alert);
    }

    public void publishDevStatusChanged(Long equipmentId, String devIndex, String channelName, String status) {
        String now = DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.now());
        HikvisionEventNotificationAlertDTO alert = HikvisionEventNotificationAlertDTO.builder()
                .eventNotificationAlert(HikvisionEventNotificationAlertDTO.EventNotificationAlertData.builder()
                        .channelID("1")
                        .dateTime(now)
                        .activePostCount(1)
                        .eventType("devStatusChanged")
                        .eventState("active")
                        .eventDescription("device status about online or offline changed")
                        .devIndex(devIndex != null ? devIndex : String.valueOf(equipmentId))
                        .channelName(channelName != null ? channelName : "Device1")
                        .status(status)
                        .build())
                .build();
        broadcastAlert(equipmentId, alert);
    }

    public boolean addDeviceToSubscription(Long subId, String devIndex, String uploadMode) {
        HikvisionSubscriptionSession session = activeSessions.get(subId);
        if (session == null || "all".equalsIgnoreCase(session.getEventMode())) {
            return false;
        }
        session.getSubscribedDevIndices().add(devIndex);
        granularDevicesBySubId.computeIfAbsent(subId, k -> new ConcurrentHashMap<>()).put(devIndex, uploadMode != null ? uploadMode : "all");
        return true;
    }

    public boolean removeDeviceFromSubscription(Long subId, String devIndex) {
        HikvisionSubscriptionSession session = activeSessions.get(subId);
        if (session == null || "all".equalsIgnoreCase(session.getEventMode())) {
            return false;
        }
        session.getSubscribedDevIndices().remove(devIndex);
        Map<String, String> map = granularDevicesBySubId.get(subId);
        if (map != null) {
            map.remove(devIndex);
        }
        return true;
    }

    public Optional<HikvisionSubscribeDevEventDTO> getSubscribedDevice(Long subId, String devIndex) {
        HikvisionSubscriptionSession session = activeSessions.get(subId);
        if (session == null || "all".equalsIgnoreCase(session.getEventMode())) {
            return Optional.empty();
        }
        Map<String, String> map = granularDevicesBySubId.get(subId);
        if (map != null && map.containsKey(devIndex)) {
            String mode = map.get(devIndex);
            HikvisionSubscribeDevEventDTO dto = HikvisionSubscribeDevEventDTO.builder()
                    .subscribeDevEvent(HikvisionSubscribeDevEventDTO.SubscribeDevEventData.builder()
                            .devIndex(devIndex)
                            .uploadMode(mode)
                            .build())
                    .build();
            return Optional.of(dto);
        }
        return Optional.empty();
    }
}
