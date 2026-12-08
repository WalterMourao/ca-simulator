package com.controlaccess.controllers;

import com.controlaccess.services.SettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SettingsControllerTest {

    @Mock
    private SettingsService settingsService;

    private SettingsController controller;

    @BeforeEach
    void setUp() {
        controller = new SettingsController(settingsService);
    }

    @Test
    @DisplayName("GET /settings deve popular maxThreads e logRetentionDays no modelo")
    void shouldPopulateSettingsOnGet() {
        when(settingsService.getMaxThreads()).thenReturn(5);
        when(settingsService.getLogRetentionDays()).thenReturn(7);

        Model model = new ConcurrentModel();
        String view = controller.getSettings(model);

        assertEquals("settings", view);
        assertEquals(5, model.getAttribute("maxThreads"));
        assertEquals(7, model.getAttribute("logRetentionDays"));
    }

    @Test
    @DisplayName("POST /settings com valores válidos deve persistir ambas as configurações")
    void shouldSaveValidSettings() {
        Model model = new ConcurrentModel();
        String view = controller.saveSettings("8", "14", model);

        assertEquals("settings", view);
        verify(settingsService).setMaxThreads(8);
        verify(settingsService).setLogRetentionDays(14);
        assertEquals("Configuração salva com sucesso.", model.getAttribute("successMessage"));
        assertEquals(8, model.getAttribute("maxThreads"));
        assertEquals(14, model.getAttribute("logRetentionDays"));
    }

    @Test
    @DisplayName("POST /settings com logRetentionDays igual a zero deve exibir erro e não salvar")
    void shouldRejectZeroLogRetentionDays() {
        when(settingsService.getMaxThreads()).thenReturn(5);
        when(settingsService.getLogRetentionDays()).thenReturn(7);

        Model model = new ConcurrentModel();
        String view = controller.saveSettings("5", "0", model);

        assertEquals("settings", view);
        verify(settingsService, never()).setMaxThreads(anyInt());
        verify(settingsService, never()).setLogRetentionDays(anyInt());
        assertEquals("O período de retenção de logs deve ser maior que zero.", model.getAttribute("errorMessage"));
        assertEquals(7, model.getAttribute("logRetentionDays"));
    }

    @Test
    @DisplayName("POST /settings com logRetentionDays não numérico deve exibir erro e não salvar")
    void shouldRejectNonNumericLogRetentionDays() {
        when(settingsService.getMaxThreads()).thenReturn(5);
        when(settingsService.getLogRetentionDays()).thenReturn(7);

        Model model = new ConcurrentModel();
        String view = controller.saveSettings("5", "abc", model);

        assertEquals("settings", view);
        verify(settingsService, never()).setMaxThreads(anyInt());
        verify(settingsService, never()).setLogRetentionDays(anyInt());
        assertEquals("Valor inválido para retenção de logs.", model.getAttribute("errorMessage"));
    }

    @Test
    @DisplayName("POST /settings com logRetentionDays vazio deve exibir erro e não salvar")
    void shouldRejectEmptyLogRetentionDays() {
        when(settingsService.getMaxThreads()).thenReturn(5);
        when(settingsService.getLogRetentionDays()).thenReturn(7);

        Model model = new ConcurrentModel();
        String view = controller.saveSettings("5", "", model);

        assertEquals("settings", view);
        verify(settingsService, never()).setMaxThreads(anyInt());
        verify(settingsService, never()).setLogRetentionDays(anyInt());
        assertEquals("Valor inválido para retenção de logs.", model.getAttribute("errorMessage"));
    }
}
