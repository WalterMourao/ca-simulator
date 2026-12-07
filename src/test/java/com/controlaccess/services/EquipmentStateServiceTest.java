package com.controlaccess.services;

import com.controlaccess.dto.EquipmentStateUpdateDTO;
import com.controlaccess.models.EquipmentState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class EquipmentStateServiceTest {

    private EquipmentStateService stateService;

    @BeforeEach
    void setUp() {
        stateService = new EquipmentStateService();
    }

    @Test
    @DisplayName("Deve inicializar estado padrão como fechado e bloqueado")
    void shouldInitializeDefaultStateAsClosedAndLocked() {
        EquipmentState state = stateService.getState(1L);

        assertNotNull(state);
        assertEquals(1L, state.getEquipmentId());
        assertFalse(state.getDoors().get(1), "Porta 1 deve iniciar fechada");
        assertFalse(state.getDoors().get(2), "Porta 2 deve iniciar fechada");
        assertEquals("none", state.getTurnstileDirection(), "Catraca deve iniciar bloqueada");
        assertFalse(state.getRelays().get(1), "Relé 1 deve iniciar desativado");
        assertFalse(state.getRelays().get(2), "Relé 2 deve iniciar desativado");
        assertFalse(state.isCollectorOpen(), "Urna/coletor deve iniciar fechada");
    }

    @Test
    @DisplayName("Deve alterar estado de portas corretamente")
    void shouldMutateDoorStates() {
        stateService.setDoorState(1L, 1, true);
        assertTrue(stateService.getState(1L).getDoors().get(1));
        assertFalse(stateService.getState(1L).getDoors().get(2));

        stateService.setDoorState(1L, 1, false);
        assertFalse(stateService.getState(1L).getDoors().get(1));
    }

    @Test
    @DisplayName("Deve alterar estado de SecBoxes corretamente")
    void shouldMutateSecBoxStates() {
        stateService.setSecBoxState(1L, 65793L, true);
        assertTrue(stateService.getState(1L).getSecBoxes().get(65793L));

        stateService.setSecBoxState(1L, 65793L, false);
        assertFalse(stateService.getState(1L).getSecBoxes().get(65793L));
    }

    @Test
    @DisplayName("Deve alterar sentidos de giro da catraca e relés")
    void shouldMutateTurnstileAndRelayStates() {
        stateService.setTurnstileDirection(1L, "clockwise");
        assertEquals("clockwise", stateService.getState(1L).getTurnstileDirection());

        stateService.setTurnstileDirection(1L, "anticlockwise");
        assertEquals("anticlockwise", stateService.getState(1L).getTurnstileDirection());

        stateService.setTurnstileDirection(1L, "both");
        assertEquals("both", stateService.getState(1L).getTurnstileDirection());

        stateService.setRelayState(1L, 1, true);
        assertTrue(stateService.getState(1L).getRelays().get(1));
    }

    @Test
    @DisplayName("Deve comutar abertura de urna de coletor")
    void shouldMutateCollectorState() {
        stateService.setCollectorOpen(1L, true);
        assertTrue(stateService.getState(1L).isCollectorOpen());

        stateService.setCollectorOpen(1L, false);
        assertFalse(stateService.getState(1L).isCollectorOpen());
    }

    @Test
    @DisplayName("Deve restaurar estado padrão ao resetar")
    void shouldResetToDefaultState() {
        stateService.setDoorState(1L, 1, true);
        stateService.setSecBoxState(1L, 999L, true);
        stateService.setTurnstileDirection(1L, "both");
        stateService.setRelayState(1L, 2, true);
        stateService.setCollectorOpen(1L, true);

        stateService.resetState(1L);

        EquipmentState state = stateService.getState(1L);
        assertFalse(state.getDoors().get(1));
        assertTrue(state.getSecBoxes().isEmpty());
        assertEquals("none", state.getTurnstileDirection());
        assertFalse(state.getRelays().get(1));
        assertFalse(state.getRelays().get(2));
        assertFalse(state.isCollectorOpen());
    }

    @Test
    @DisplayName("Deve aplicar atualizações manuais via DTO com sucesso")
    void shouldApplyManualUpdatesViaDto() {
        // Atualizar porta
        stateService.updateState(1L, EquipmentStateUpdateDTO.builder()
                .targetType("DOOR")
                .targetId(1L)
                .stateValue("true")
                .build());
        assertTrue(stateService.getState(1L).getDoors().get(1));

        // Atualizar catraca
        stateService.updateState(1L, EquipmentStateUpdateDTO.builder()
                .targetType("TURNSTILE")
                .stateValue("anticlockwise")
                .build());
        assertEquals("anticlockwise", stateService.getState(1L).getTurnstileDirection());

        // Atualizar coletor
        stateService.updateState(1L, EquipmentStateUpdateDTO.builder()
                .targetType("COLLECTOR")
                .stateValue("true")
                .build());
        assertTrue(stateService.getState(1L).isCollectorOpen());

        // Reset manual
        stateService.updateState(1L, EquipmentStateUpdateDTO.builder()
                .targetType("RESET")
                .build());
        assertFalse(stateService.getState(1L).getDoors().get(1));
        assertEquals("none", stateService.getState(1L).getTurnstileDirection());
        assertFalse(stateService.getState(1L).isCollectorOpen());
    }

    @Test
    @DisplayName("Deve lançar exceção ao consultar com ID nulo")
    void shouldThrowExceptionWhenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () -> stateService.getState(null));
    }

    @Test
    @DisplayName("Deve suportar operações concorrentes sem inconsistência")
    void shouldSupportConcurrentOperations() throws InterruptedException {
        int threads = 10;
        int operationsPerThread = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch latch = new CountDownLatch(threads);

        for (int i = 0; i < threads; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < operationsPerThread; j++) {
                        stateService.setDoorState(1L, 1, (j % 2 == 0));
                        stateService.setTurnstileDirection(1L, (threadId % 2 == 0) ? "clockwise" : "both");
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        executor.shutdown();

        EquipmentState state = stateService.getState(1L);
        assertNotNull(state);
        assertNotNull(state.getDoors().get(1));
        assertNotNull(state.getTurnstileDirection());
    }
}
