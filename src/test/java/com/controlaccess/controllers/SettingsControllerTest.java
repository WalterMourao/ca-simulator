package com.controlaccess.controllers;

import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.services.SettingsService;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

public class SettingsControllerTest extends BaseE2ETest {

    @MockBean
    private SettingsService settingsService;

    @Test
    void testGetSettings() {
        when(settingsService.getMaxThreads()).thenReturn(5);

        page.navigate(getBaseUrl() + "/settings");
        assertTrue(page.content().contains("settings") || page.content().contains("Configurações") || page.locator("input[name='maxThreads']").count() > 0);
    }

    @Test
    void testPostSettingsSuccess() {
        APIResponse response = postForm("/settings", RequestOptions.create()
                .setForm(FormData.create().set("maxThreads", "10")));

        assertEquals(200, response.status());
        assertTrue(response.text().contains("Configuração salva com sucesso."));
        verify(settingsService).setMaxThreads(10);
    }

    @Test
    void testPostSettingsInvalidZero() {
        APIResponse response = postForm("/settings", RequestOptions.create()
                .setForm(FormData.create().set("maxThreads", "0")));

        assertEquals(200, response.status());
        assertTrue(response.text().contains("O valor deve ser maior que zero."));
    }

    @Test
    void testPostSettingsInvalidFormat() {
        APIResponse response = postForm("/settings", RequestOptions.create()
                .setForm(FormData.create().set("maxThreads", "abc")));

        assertEquals(200, response.status());
        assertTrue(response.text().contains("Valor inválido para maxThreads."));
    }
}
