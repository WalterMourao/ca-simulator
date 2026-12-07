package com.controlaccess.services.hikvision;

import com.controlaccess.dto.hikvision.HikvisionEventNotificationAlertDTO;
import com.controlaccess.dto.hikvision.HikvisionHttpHostNotificationListDTO;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.hikvision.HikvisionAlarmListeningServer;
import com.controlaccess.models.hikvision.HikvisionObjectRecord;
import com.controlaccess.repositories.hikvision.HikvisionObjectSchemaRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;

@Service
public class HikvisionAlarmListeningService {

    private static final Logger logger = LoggerFactory.getLogger(HikvisionAlarmListeningService.class);
    public static final String OBJECT_TYPE = "http_host_notification";

    private final HikvisionObjectSchemaRepository objectSchemaRepository;
    private final ObjectMapper objectMapper;
    private final EquipmentRepository equipmentRepository;
    private final SimulationEngineService simulationEngineService;
    private final HttpClient httpClient;

    public HikvisionAlarmListeningService(HikvisionObjectSchemaRepository objectSchemaRepository,
                                         ObjectMapper objectMapper) {
        this(objectSchemaRepository, objectMapper, null, null);
    }

    @Autowired
    public HikvisionAlarmListeningService(HikvisionObjectSchemaRepository objectSchemaRepository,
                                         ObjectMapper objectMapper,
                                         @Autowired(required = false) EquipmentRepository equipmentRepository,
                                         @Autowired(required = false) SimulationEngineService simulationEngineService) {
        this.objectSchemaRepository = objectSchemaRepository;
        this.objectMapper = objectMapper;
        this.equipmentRepository = equipmentRepository;
        this.simulationEngineService = simulationEngineService;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public List<HikvisionAlarmListeningServer> getListeningServers(Equipment equipment) {
        List<HikvisionObjectRecord> records = objectSchemaRepository.findByObject(equipment, OBJECT_TYPE);
        List<HikvisionAlarmListeningServer> servers = new ArrayList<>();
        for (HikvisionObjectRecord record : records) {
            try {
                HikvisionAlarmListeningServer server = objectMapper.readValue(record.getContent(), HikvisionAlarmListeningServer.class);
                servers.add(server);
            } catch (Exception e) {
                logger.warn("Erro ao deserializar servidor de escuta Hikvision {}: {}", record.getId(), e.getMessage());
            }
        }
        servers.sort(Comparator.comparing(HikvisionAlarmListeningServer::getId, Comparator.nullsLast(String::compareTo)));
        return servers;
    }

    public HikvisionHttpHostNotificationListDTO getListeningServerDTO(Equipment equipment) {
        List<HikvisionAlarmListeningServer> servers = getListeningServers(equipment);
        List<HikvisionHttpHostNotificationListDTO.HttpHostNotificationItem> items = new ArrayList<>();

        for (HikvisionAlarmListeningServer server : servers) {
            HikvisionHttpHostNotificationListDTO.HttpHostNotificationData data =
                    HikvisionHttpHostNotificationListDTO.HttpHostNotificationData.builder()
                            .id(server.getId())
                            .url(server.getUrl())
                            .protocolType(server.getProtocolType() != null ? server.getProtocolType() : "HTTP")
                            .addressingFormatType(server.getAddressingFormatType() != null ? server.getAddressingFormatType() : "ipaddress")
                            .hostName(server.getHostName())
                            .ipAddress(server.getIpAddress())
                            .portNo(server.getPortNo())
                            .enable(server.getEnable())
                            .subscribeEvent(HikvisionHttpHostNotificationListDTO.SubscribeEventData.builder()
                                    .heartbeat(server.getHeartbeat() != null ? server.getHeartbeat() : 30)
                                    .eventMode(server.getEventMode() != null ? server.getEventMode() : "all")
                                    .minorEvent(server.getMinorEvent())
                                    .build())
                            .build();

            items.add(HikvisionHttpHostNotificationListDTO.HttpHostNotificationItem.builder()
                    .httpHostNotification(data)
                    .build());
        }

        return HikvisionHttpHostNotificationListDTO.builder()
                .httpHostNotificationList(items)
                .build();
    }

    public void validateServer(HikvisionAlarmListeningServer server) {
        if (server == null) {
            throw new IllegalArgumentException("Servidor de escuta de alarme não pode ser nulo.");
        }
        if (server.getUrl() == null || server.getUrl().trim().isEmpty()) {
            throw new IllegalArgumentException("URL do servidor de escuta é obrigatória.");
        }
        if (server.getPortNo() == null || server.getPortNo() < 1 || server.getPortNo() > 65535) {
            throw new IllegalArgumentException("Porta inválida (deve estar entre 1 e 65535).");
        }
        String addrType = server.getAddressingFormatType();
        if ("hostname".equalsIgnoreCase(addrType)) {
            if (server.getHostName() == null || server.getHostName().trim().isEmpty()) {
                throw new IllegalArgumentException("hostName é obrigatório quando addressingFormatType é hostname.");
            }
        } else {
            if (server.getIpAddress() == null || server.getIpAddress().trim().isEmpty()) {
                throw new IllegalArgumentException("ipAddress é obrigatório quando addressingFormatType é ipaddress.");
            }
        }
        if ("list".equalsIgnoreCase(server.getEventMode())) {
            if (server.getMinorEvent() == null || server.getMinorEvent().trim().isEmpty()) {
                throw new IllegalArgumentException("minorEvent é obrigatório quando eventMode é list.");
            }
        }
    }

    public void addOrUpdateListeningServers(Equipment equipment, HikvisionHttpHostNotificationListDTO dto) {
        if (dto == null || dto.getHttpHostNotificationList() == null) {
            return;
        }

        for (HikvisionHttpHostNotificationListDTO.HttpHostNotificationItem item : dto.getHttpHostNotificationList()) {
            if (item == null || item.getHttpHostNotification() == null) continue;
            HikvisionHttpHostNotificationListDTO.HttpHostNotificationData data = item.getHttpHostNotification();

            HikvisionAlarmListeningServer server = fromDTO(equipment.getId(), data);
            validateServer(server);

            saveServer(equipment, server);
        }
    }

    public void setListeningServers(Equipment equipment, HikvisionHttpHostNotificationListDTO dto) {
        // PUT substitui integralmente a lista existente
        objectSchemaRepository.deleteByObject(equipment, OBJECT_TYPE);

        if (dto != null && dto.getHttpHostNotificationList() != null) {
            for (HikvisionHttpHostNotificationListDTO.HttpHostNotificationItem item : dto.getHttpHostNotificationList()) {
                if (item == null || item.getHttpHostNotification() == null) continue;
                HikvisionHttpHostNotificationListDTO.HttpHostNotificationData data = item.getHttpHostNotification();

                HikvisionAlarmListeningServer server = fromDTO(equipment.getId(), data);
                validateServer(server);

                saveServer(equipment, server);
            }
        }
    }

    public void deleteAllListeningServers(Equipment equipment) {
        objectSchemaRepository.deleteByObject(equipment, OBJECT_TYPE);
    }

    private void saveServer(Equipment equipment, HikvisionAlarmListeningServer server) {
        server.setUpdatedAt(LocalDateTime.now());
        Map<String, Object> map = objectMapper.convertValue(server, new TypeReference<Map<String, Object>>() {});
        Long recordId = null;
        try {
            recordId = Long.parseLong(server.getId());
        } catch (Exception ignored) {}
        if (recordId != null) {
            map.put("id", recordId);
        }
        objectSchemaRepository.save(equipment, OBJECT_TYPE, map);
    }

    private HikvisionAlarmListeningServer fromDTO(Long equipmentId, HikvisionHttpHostNotificationListDTO.HttpHostNotificationData data) {
        Integer heartbeat = 30;
        String eventMode = "all";
        String minorEvent = null;
        if (data.getSubscribeEvent() != null) {
            if (data.getSubscribeEvent().getHeartbeat() != null) {
                heartbeat = data.getSubscribeEvent().getHeartbeat();
            }
            if (data.getSubscribeEvent().getEventMode() != null) {
                eventMode = data.getSubscribeEvent().getEventMode();
            }
            minorEvent = data.getSubscribeEvent().getMinorEvent();
        }

        String serverId = data.getId();
        if (serverId == null || serverId.trim().isEmpty()) {
            serverId = "1";
        }

        return HikvisionAlarmListeningServer.builder()
                .id(serverId)
                .equipmentId(equipmentId)
                .url(data.getUrl())
                .protocolType(data.getProtocolType() != null ? data.getProtocolType() : "HTTP")
                .addressingFormatType(data.getAddressingFormatType() != null ? data.getAddressingFormatType() : "ipaddress")
                .hostName(data.getHostName())
                .ipAddress(data.getIpAddress())
                .portNo(data.getPortNo() != null ? data.getPortNo() : 80)
                .enable(data.getEnable() != null ? data.getEnable() : true)
                .heartbeat(heartbeat)
                .eventMode(eventMode)
                .minorEvent(minorEvent)
                .build();
    }

    /**
     * Despacha evento de acesso aos servidores de escuta configurados para o equipamento.
     */
    public void dispatchAccessEvent(Equipment equipment, HikvisionEventNotificationAlertDTO eventAlert) {
        if (equipment == null || eventAlert == null) return;
        List<HikvisionAlarmListeningServer> servers = getListeningServers(equipment);
        if (servers.isEmpty()) return;

        Integer subEventType = null;
        if (eventAlert.getEventNotificationAlert() != null &&
                eventAlert.getEventNotificationAlert().getAccessControllerEvent() != null) {
            subEventType = eventAlert.getEventNotificationAlert().getAccessControllerEvent().getSubEventType();
        }

        for (HikvisionAlarmListeningServer server : servers) {
            if (Boolean.FALSE.equals(server.getEnable())) continue;

            if ("list".equalsIgnoreCase(server.getEventMode())) {
                if (subEventType == null || !matchesMinorEvent(server.getMinorEvent(), subEventType)) {
                    continue; // Evento não elegível pelo filtro
                }
            }

            sendPushNotificationAsync(server, eventAlert);
        }
    }

    private boolean matchesMinorEvent(String minorEventFilter, int subEventType) {
        if (minorEventFilter == null || minorEventFilter.trim().isEmpty()) return false;
        String[] parts = minorEventFilter.split(",");
        String target = String.valueOf(subEventType);
        for (String p : parts) {
            if (p.trim().equals(target)) {
                return true;
            }
        }
        return false;
    }

    public CompletableFuture<Void> sendPushNotificationAsync(HikvisionAlarmListeningServer server, Object payload) {
        return CompletableFuture.runAsync(() -> {
            try {
                String targetUrl = server.getTargetUrl();
                String json = objectMapper.writeValueAsString(payload);

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(targetUrl))
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(json))
                        .build();

                httpClient.sendAsync(request, HttpResponse.BodyHandlers.discarding())
                        .thenAccept(rsp -> logger.debug("Push para {} retornou HTTP {}", targetUrl, rsp.statusCode()))
                        .exceptionally(ex -> {
                            logger.warn("Falha de conexão com servidor de escuta {}: {}", targetUrl, ex.getMessage());
                            return null;
                        });
            } catch (Exception e) {
                logger.warn("Erro ao despachar notificação para servidor de escuta {}: {}", server.getId(), e.getMessage());
            }
        });
    }

    /**
     * Envia batimento cardíaco para um servidor específico.
     */
    public void sendHeartbeatToServer(Equipment equipment, HikvisionAlarmListeningServer server) {
        HikvisionEventNotificationAlertDTO heartbeatAlert = HikvisionEventNotificationAlertDTO.builder()
                .eventNotificationAlert(HikvisionEventNotificationAlertDTO.EventNotificationAlertData.builder()
                        .channelID("1")
                        .dateTime(LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME))
                        .dataTime(LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME))
                        .activePostCount(1)
                        .eventType("heartBeat")
                        .eventState("active")
                        .eventDescription("Heart Beat")
                        .devIndex(String.valueOf(equipment.getId()))
                        .build())
                .build();

        sendPushNotificationAsync(server, heartbeatAlert);
        server.setLastHeartbeatSent(LocalDateTime.now());
    }

    @Scheduled(fixedRate = 5000)
    public void sendPeriodicHeartbeats() {
        if (equipmentRepository == null || simulationEngineService == null) return;
        List<Equipment> hikvisionEquipments;
        try {
            hikvisionEquipments = equipmentRepository.findByBrandAndActiveTrue(EquipmentBrand.HIKVISION);
        } catch (Exception e) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        for (Equipment eq : hikvisionEquipments) {
            if (!simulationEngineService.isRunning(eq.getId())) continue;
            List<HikvisionAlarmListeningServer> servers = getListeningServers(eq);
            for (HikvisionAlarmListeningServer server : servers) {
                if (Boolean.FALSE.equals(server.getEnable())) continue;
                int interval = server.getHeartbeat() != null ? server.getHeartbeat() : 30;
                LocalDateTime lastSent = server.getLastHeartbeatSent();
                if (lastSent == null || Duration.between(lastSent, now).getSeconds() >= interval) {
                    sendHeartbeatToServer(eq, server);
                    saveServer(eq, server);
                }
            }
        }
    }
}
