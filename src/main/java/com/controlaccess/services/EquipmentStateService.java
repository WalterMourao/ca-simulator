package com.controlaccess.services;

import com.controlaccess.dto.EquipmentStateUpdateDTO;
import com.controlaccess.models.EquipmentState;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Serviço responsável por gerenciar os estados em memória de portas, relés,
 * catracas e coletores de cada equipamento simulado.
 */
@Service
public class EquipmentStateService {

    private final Map<Long, EquipmentState> states = new ConcurrentHashMap<>();

    /**
     * Obtém o estado atual do equipamento. Caso ainda não exista no mapa,
     * inicializa com o estado padrão (portas e urna fechadas, catraca bloqueada).
     */
    public EquipmentState getState(Long equipmentId) {
        if (equipmentId == null) {
            throw new IllegalArgumentException("equipmentId cannot be null");
        }
        return states.computeIfAbsent(equipmentId, EquipmentState::new);
    }

    public void setDoorState(Long equipmentId, int doorId, boolean open) {
        getState(equipmentId).setDoorState(doorId, open);
    }

    public void setSecBoxState(Long equipmentId, long secBoxId, boolean open) {
        getState(equipmentId).setSecBoxState(secBoxId, open);
    }

    public void setTurnstileDirection(Long equipmentId, String direction) {
        getState(equipmentId).setTurnstileDirection(direction);
    }

    public void setRelayState(Long equipmentId, int relayId, boolean active) {
        getState(equipmentId).setRelayState(relayId, active);
    }

    public void setCollectorOpen(Long equipmentId, boolean open) {
        getState(equipmentId).setCollectorOpen(open);
    }

    public void resetState(Long equipmentId) {
        getState(equipmentId).reset();
    }

    public void removeState(Long equipmentId) {
        if (equipmentId != null) {
            states.remove(equipmentId);
        }
    }

    /**
     * Aplica uma alteração manual com base nas informações do DTO de atualização.
     */
    public void updateState(Long equipmentId, EquipmentStateUpdateDTO updateDTO) {
        if (updateDTO == null || updateDTO.getTargetType() == null) {
            return;
        }

        String type = updateDTO.getTargetType().toUpperCase().trim();
        switch (type) {
            case "DOOR":
                int doorId = updateDTO.getTargetId() != null ? updateDTO.getTargetId().intValue() : 1;
                boolean doorOpen = Boolean.parseBoolean(updateDTO.getStateValue());
                setDoorState(equipmentId, doorId, doorOpen);
                break;

            case "SEC_BOX":
                long secBoxId = updateDTO.getTargetId() != null ? updateDTO.getTargetId() : 0L;
                boolean secBoxOpen = Boolean.parseBoolean(updateDTO.getStateValue());
                setSecBoxState(equipmentId, secBoxId, secBoxOpen);
                break;

            case "TURNSTILE":
                setTurnstileDirection(equipmentId, updateDTO.getStateValue());
                break;

            case "RELAY":
                int relayId = updateDTO.getTargetId() != null ? updateDTO.getTargetId().intValue() : 1;
                boolean relayActive = Boolean.parseBoolean(updateDTO.getStateValue());
                setRelayState(equipmentId, relayId, relayActive);
                break;

            case "COLLECTOR":
                boolean collectorOpen = Boolean.parseBoolean(updateDTO.getStateValue());
                setCollectorOpen(equipmentId, collectorOpen);
                break;

            case "RESET":
                resetState(equipmentId);
                break;

            default:
                throw new IllegalArgumentException("Unsupported state target type: " + updateDTO.getTargetType());
        }
    }
}
