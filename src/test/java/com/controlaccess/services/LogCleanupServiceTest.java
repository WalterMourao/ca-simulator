package com.controlaccess.services;

import com.controlaccess.repositories.AccessLogRepository;
import com.controlaccess.repositories.ScriptExecutionLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogCleanupServiceTest {

    @Mock
    private SettingsService settingsService;

    @Mock
    private AccessLogRepository accessLogRepository;

    @Mock
    private ScriptExecutionLogRepository scriptExecutionLogRepository;

    private LogCleanupService logCleanupService;

    @BeforeEach
    void setUp() {
        logCleanupService = new LogCleanupService(
                settingsService,
                accessLogRepository,
                scriptExecutionLogRepository
        );
    }

    @Test
    @DisplayName("Deve remover logs de acesso e de execução de scripts anteriores ao período configurado")
    void shouldDeleteLogsOlderThanConfiguredRetentionDays() {
        when(settingsService.getLogRetentionDays()).thenReturn(10);
        when(accessLogRepository.deleteByTimestampBefore(any())).thenReturn(3L);
        when(scriptExecutionLogRepository.deleteByExecutionTimeBefore(any())).thenReturn(2L);

        LocalDateTime beforeCall = LocalDateTime.now();
        logCleanupService.cleanupOldLogs();
        LocalDateTime afterCall = LocalDateTime.now();

        ArgumentCaptor<LocalDateTime> accessCutoffCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> scriptCutoffCaptor = ArgumentCaptor.forClass(LocalDateTime.class);

        verify(accessLogRepository).deleteByTimestampBefore(accessCutoffCaptor.capture());
        verify(scriptExecutionLogRepository).deleteByExecutionTimeBefore(scriptCutoffCaptor.capture());

        LocalDateTime expectedMin = beforeCall.minusDays(10).minusSeconds(1);
        LocalDateTime expectedMax = afterCall.minusDays(10).plusSeconds(1);

        assertFalse(accessCutoffCaptor.getValue().isBefore(expectedMin));
        assertFalse(accessCutoffCaptor.getValue().isAfter(expectedMax));
        assertFalse(scriptCutoffCaptor.getValue().isBefore(expectedMin));
        assertFalse(scriptCutoffCaptor.getValue().isAfter(expectedMax));
    }

    @Test
    @DisplayName("Deve configurar agendamento diário às 00:00 e execução na inicialização")
    void shouldHaveMidnightCronAndStartupEventListenerAnnotations() throws NoSuchMethodException {
        Method startupMethod = LogCleanupService.class.getMethod("onApplicationReady");
        EventListener eventListener = startupMethod.getAnnotation(EventListener.class);
        assertNotNull(eventListener, "onApplicationReady deve possuir @EventListener");
        assertEquals(1, eventListener.value().length);
        assertEquals(ApplicationReadyEvent.class, eventListener.value()[0]);

        Method scheduledMethod = LogCleanupService.class.getMethod("cleanupOldLogs");
        Scheduled scheduled = scheduledMethod.getAnnotation(Scheduled.class);
        assertNotNull(scheduled, "cleanupOldLogs deve possuir @Scheduled");
        assertEquals("0 0 0 * * *", scheduled.cron());
    }

    @Test
    @DisplayName("Deve concluir normalmente quando não houver logs elegíveis para remoção")
    void shouldCompleteGracefullyWhenNoLogsDeleted() {
        when(settingsService.getLogRetentionDays()).thenReturn(7);
        when(accessLogRepository.deleteByTimestampBefore(any())).thenReturn(0L);
        when(scriptExecutionLogRepository.deleteByExecutionTimeBefore(any())).thenReturn(0L);

        assertDoesNotThrow(() -> logCleanupService.onApplicationReady());
        verify(accessLogRepository).deleteByTimestampBefore(any());
        verify(scriptExecutionLogRepository).deleteByExecutionTimeBefore(any());
    }

    @Test
    @DisplayName("Não deve propagar exceção quando ocorrer falha na limpeza de logs de acesso")
    void shouldNotPropagateExceptionWhenAccessLogDeletionFails() {
        when(settingsService.getLogRetentionDays()).thenReturn(7);
        when(accessLogRepository.deleteByTimestampBefore(any()))
                .thenThrow(new RuntimeException("Erro simulado no banco"));

        assertDoesNotThrow(() -> logCleanupService.cleanupOldLogs());
    }

    @Test
    @DisplayName("Não deve propagar exceção quando ocorrer falha ao ler configuração de retenção")
    void shouldNotPropagateExceptionWhenSettingsServiceFails() {
        when(settingsService.getLogRetentionDays())
                .thenThrow(new RuntimeException("Falha ao consultar configuração"));

        assertDoesNotThrow(() -> logCleanupService.onApplicationReady());
        verifyNoInteractions(accessLogRepository, scriptExecutionLogRepository);
    }
}
