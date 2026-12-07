package com.controlaccess.services.controlId;

import com.controlaccess.dto.controlid.ControlIdActionRequestDTO;
import com.controlaccess.dto.controlid.ControlIdRemoteUserAuthorizationDTO;
import com.controlaccess.models.AccessLog;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.User;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.controlId.UserSchemaRepository;
import com.controlaccess.services.AccessLogService;
import com.controlaccess.services.EquipmentStateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ControlIdAuthorizationEventService {

    private static final Logger logger = LoggerFactory.getLogger(ControlIdAuthorizationEventService.class);

    private final EquipmentRepository equipmentRepository;
    private final UserSchemaRepository userSchemaRepository;
    private final EquipmentStateService equipmentStateService;
    private final AccessLogService accessLogService;

    public ControlIdAuthorizationEventService(EquipmentRepository equipmentRepository,
                                             UserSchemaRepository userSchemaRepository,
                                             EquipmentStateService equipmentStateService,
                                             AccessLogService accessLogService) {
        this.equipmentRepository = equipmentRepository;
        this.userSchemaRepository = userSchemaRepository;
        this.equipmentStateService = equipmentStateService;
        this.accessLogService = accessLogService;
    }

    /**
     * Dispara o evento de autorização remota a partir de um DTO completo.
     */
    public void triggerAuthorization(Long equipmentId, ControlIdRemoteUserAuthorizationDTO dto) {
        if (equipmentId == null) {
            throw new IllegalArgumentException("Equipment ID cannot be null");
        }
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment not found with ID: " + equipmentId));

        if (dto == null) {
            throw new IllegalArgumentException("Authorization event DTO cannot be null");
        }
        if (dto.getEvent() == null) {
            throw new IllegalArgumentException("Authorization event code cannot be null");
        }

        logger.info("Triggering remote user authorization event {} on equipment {}", dto.getEvent(), equipmentId);

        // 1. Executa as ações de hardware solicitadas (se houver)
        if (dto.getActions() != null && !dto.getActions().isEmpty()) {
            executeHardwareActions(equipmentId, dto.getActions());
        }

        // 2. Grava o log de auditoria do evento
        String personName = (dto.getUserName() != null && !dto.getUserName().trim().isEmpty())
                ? dto.getUserName().trim()
                : (dto.getUserId() != null ? "User #" + dto.getUserId() : "Não identificado");

        String statusDescription = mapEventStatus(dto.getEvent());

        AccessLog log = new AccessLog();
        log.setEquipment(equipment);
        log.setPersonName(personName);
        log.setStatus(statusDescription);
        log.setTimestamp(LocalDateTime.now());
        accessLogService.save(log);
    }

    /**
     * Dispara o evento de autorização remota a partir do ID do usuário cadastrado.
     */
    public void triggerAuthorizationByUserId(Long equipmentId, Long userId) {
        if (equipmentId == null) {
            throw new IllegalArgumentException("Equipment ID cannot be null");
        }
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment not found with ID: " + equipmentId));

        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null");
        }

        User user = userSchemaRepository.findById(equipment, userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID " + userId + " in equipment " + equipmentId));

        ControlIdRemoteUserAuthorizationDTO dto = ControlIdRemoteUserAuthorizationDTO.builder()
                .event(7) // Acesso Concedido
                .userId(user.getId())
                .userName(user.getName())
                .userImage(false)
                .portalId(1)
                .actions(List.of(
                        ControlIdActionRequestDTO.ActionItem.builder()
                                .action("door")
                                .parameters("door=1")
                                .build()
                ))
                .build();

        triggerAuthorization(equipmentId, dto);
    }

    /**
     * Dispara o evento de autorização remota a partir do Nome do usuário cadastrado.
     * Em caso de haver mais de um usuário com o mesmo nome, seleciona o primeiro retornado.
     */
    public void triggerAuthorizationByUserName(Long equipmentId, String userName) {
        if (equipmentId == null) {
            throw new IllegalArgumentException("Equipment ID cannot be null");
        }
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment not found with ID: " + equipmentId));

        if (userName == null || userName.trim().isEmpty()) {
            throw new IllegalArgumentException("User name cannot be null or empty");
        }

        User user = userSchemaRepository.findFirstByName(equipment, userName.trim())
                .orElseThrow(() -> new IllegalArgumentException("User not found with name '" + userName.trim() + "' in equipment " + equipmentId));

        ControlIdRemoteUserAuthorizationDTO dto = ControlIdRemoteUserAuthorizationDTO.builder()
                .event(7) // Acesso Concedido
                .userId(user.getId())
                .userName(user.getName())
                .userImage(false)
                .portalId(1)
                .actions(List.of(
                        ControlIdActionRequestDTO.ActionItem.builder()
                                .action("door")
                                .parameters("door=1")
                                .build()
                ))
                .build();

        triggerAuthorization(equipmentId, dto);
    }

    private void executeHardwareActions(Long equipmentId, List<ControlIdActionRequestDTO.ActionItem> actions) {
        for (ControlIdActionRequestDTO.ActionItem item : actions) {
            if (item == null || item.getAction() == null) continue;
            String action = item.getAction().toLowerCase().trim();
            Map<String, String> params = parseParameters(item.getParametersAsString());

            switch (action) {
                case "door":
                    int doorId = 1;
                    if (params.containsKey("door")) {
                        try {
                            doorId = Integer.parseInt(params.get("door"));
                        } catch (NumberFormatException ignored) {}
                    }
                    equipmentStateService.setDoorState(equipmentId, doorId, true);
                    break;

                case "sec_box":
                    long secBoxId = 0L;
                    if (params.containsKey("id")) {
                        try {
                            secBoxId = Long.parseLong(params.get("id"));
                        } catch (NumberFormatException ignored) {}
                    }
                    equipmentStateService.setSecBoxState(equipmentId, secBoxId, true);
                    break;

                case "catra":
                    if (params.containsKey("allow")) {
                        equipmentStateService.setTurnstileDirection(equipmentId, params.get("allow"));
                    }
                    if (params.containsKey("relay")) {
                        try {
                            int relay = Integer.parseInt(params.get("relay"));
                            equipmentStateService.setRelayState(equipmentId, relay, true);
                        } catch (NumberFormatException ignored) {}
                    }
                    break;

                case "open_collector":
                    equipmentStateService.setCollectorOpen(equipmentId, true);
                    break;

                default:
                    logger.warn("Unknown action in remote user authorization: {}", action);
            }
        }
    }

    private Map<String, String> parseParameters(String parameters) {
        if (parameters == null || parameters.trim().isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, String> result = new HashMap<>();
        String[] pairs = parameters.split(",");
        for (String pair : pairs) {
            String[] kv = pair.split("=");
            if (kv.length == 2) {
                result.put(kv[0].trim().toLowerCase(), kv[1].trim());
            } else if (kv.length == 1 && !kv[0].trim().isEmpty()) {
                result.put(kv[0].trim().toLowerCase(), "");
            }
        }
        return result;
    }

    private String mapEventStatus(int eventCode) {
        return switch (eventCode) {
            case 1 -> "EQUIPAMENTO INVALIDO";
            case 2 -> "PARAMETROS INVALIDOS";
            case 3 -> "NAO IDENTIFICADO";
            case 4 -> "IDENTIFICACAO PENDENTE";
            case 5 -> "TEMPO ESGOTADO";
            case 6 -> "ACESSO NEGADO";
            case 7 -> "ACESSO CONCEDIDO";
            case 8 -> "ACESSO PENDENTE";
            case 9 -> "NAO ADMINISTRADOR";
            case 10 -> "ACESSO NAO IDENTIFICADO";
            case 11 -> "ACESSO POR BOTOEIRA";
            case 12 -> "ACESSO PELA WEB";
            case 13 -> "DESISTENCIA ENTRADA";
            case 14 -> "SEM RESPOSTA";
            case 15 -> "ACESSO PELA INTERFONIA";
            default -> "EVENTO " + eventCode;
        };
    }
}
