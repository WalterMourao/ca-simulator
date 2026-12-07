package com.controlaccess.models;

import lombok.Data;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Representa o estado operacional e transitório dos atuadores e sensores
 * de um equipamento em simulação (portas, SecBoxes, catraca, relés e urna).
 */
@Data
public class EquipmentState {

    private final Long equipmentId;
    private final Map<Integer, Boolean> doors = new ConcurrentHashMap<>();
    private final Map<Long, Boolean> secBoxes = new ConcurrentHashMap<>();
    private volatile String turnstileDirection = "none";
    private final Map<Integer, Boolean> relays = new ConcurrentHashMap<>();
    private volatile boolean collectorOpen = false;
    private volatile Instant lastUpdated = Instant.now();

    public EquipmentState(Long equipmentId) {
        this.equipmentId = equipmentId;
        reset();
    }

    /**
     * Restaura o estado operacional para o padrão de repouso (todas as portas,
     * relés e urna fechadas, e catraca bloqueada nos dois sentidos).
     */
    public synchronized void reset() {
        this.doors.clear();
        this.doors.put(1, false);
        this.doors.put(2, false);

        this.secBoxes.clear();

        this.relays.clear();
        this.relays.put(1, false);
        this.relays.put(2, false);

        this.turnstileDirection = "none";
        this.collectorOpen = false;
        this.lastUpdated = Instant.now();
    }

    public synchronized void setDoorState(int doorId, boolean open) {
        this.doors.put(doorId, open);
        this.lastUpdated = Instant.now();
    }

    public synchronized void setSecBoxState(long secBoxId, boolean open) {
        this.secBoxes.put(secBoxId, open);
        this.lastUpdated = Instant.now();
    }

    public synchronized void setTurnstileDirection(String direction) {
        this.turnstileDirection = (direction != null && !direction.isBlank()) ? direction.toLowerCase().trim() : "none";
        this.lastUpdated = Instant.now();
    }

    public synchronized void setRelayState(int relayId, boolean active) {
        this.relays.put(relayId, active);
        this.lastUpdated = Instant.now();
    }

    public synchronized void setCollectorOpen(boolean open) {
        this.collectorOpen = open;
        this.lastUpdated = Instant.now();
    }
}
