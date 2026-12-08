package com.controlaccess.services;

import com.controlaccess.models.GlobalConfiguration;
import com.controlaccess.repositories.GlobalConfigurationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SettingsServiceTest {

    @Mock
    private GlobalConfigurationRepository globalConfigurationRepository;

    private SettingsService settingsService;

    @BeforeEach
    void setUp() {
        settingsService = new SettingsService(globalConfigurationRepository);
    }

    @Test
    @DisplayName("Deve inicializar LOG_RETENTION_DAYS com valor padrão 7 quando ausente")
    void shouldInitializeDefaultLogRetentionDaysOnInit() {
        when(globalConfigurationRepository.findById("MAX_THREADS"))
                .thenReturn(Optional.of(new GlobalConfiguration("MAX_THREADS", "5")));
        when(globalConfigurationRepository.findById("LOG_RETENTION_DAYS"))
                .thenReturn(Optional.empty());

        settingsService.init();

        ArgumentCaptor<GlobalConfiguration> captor = ArgumentCaptor.forClass(GlobalConfiguration.class);
        verify(globalConfigurationRepository).save(captor.capture());
        assertEquals("LOG_RETENTION_DAYS", captor.getValue().getConfigKey());
        assertEquals("7", captor.getValue().getConfigValue());
    }

    @Test
    @DisplayName("Deve retornar o valor salvo de retenção de logs")
    void shouldReturnConfiguredLogRetentionDays() {
        when(globalConfigurationRepository.findById("LOG_RETENTION_DAYS"))
                .thenReturn(Optional.of(new GlobalConfiguration("LOG_RETENTION_DAYS", "15")));

        assertEquals(15, settingsService.getLogRetentionDays());
    }

    @Test
    @DisplayName("Deve salvar novo valor válido de retenção de logs")
    void shouldSaveValidLogRetentionDays() {
        settingsService.setLogRetentionDays(30);

        ArgumentCaptor<GlobalConfiguration> captor = ArgumentCaptor.forClass(GlobalConfiguration.class);
        verify(globalConfigurationRepository).save(captor.capture());
        assertEquals("LOG_RETENTION_DAYS", captor.getValue().getConfigKey());
        assertEquals("30", captor.getValue().getConfigValue());
    }

    @Test
    @DisplayName("Deve retornar padrão 7 quando configuração não existir no banco")
    void shouldFallbackToDefaultWhenMissingInDatabase() {
        when(globalConfigurationRepository.findById("LOG_RETENTION_DAYS"))
                .thenReturn(Optional.empty());

        assertEquals(7, settingsService.getLogRetentionDays());
    }

    @Test
    @DisplayName("Deve retornar padrão 7 quando valor armazenado no banco for não numérico ou inválido")
    void shouldFallbackToDefaultWhenDatabaseValueCorrupted() {
        when(globalConfigurationRepository.findById("LOG_RETENTION_DAYS"))
                .thenReturn(Optional.of(new GlobalConfiguration("LOG_RETENTION_DAYS", "invalido")));
        assertEquals(7, settingsService.getLogRetentionDays());

        when(globalConfigurationRepository.findById("LOG_RETENTION_DAYS"))
                .thenReturn(Optional.of(new GlobalConfiguration("LOG_RETENTION_DAYS", "0")));
        assertEquals(7, settingsService.getLogRetentionDays());
    }

    @Test
    @DisplayName("Deve lançar IllegalArgumentException ao tentar salvar retenção menor ou igual a zero")
    void shouldThrowWhenLogRetentionDaysNotPositive() {
        assertThrows(IllegalArgumentException.class, () -> settingsService.setLogRetentionDays(0));
        assertThrows(IllegalArgumentException.class, () -> settingsService.setLogRetentionDays(-3));
        verify(globalConfigurationRepository, never()).save(any());
    }
}
