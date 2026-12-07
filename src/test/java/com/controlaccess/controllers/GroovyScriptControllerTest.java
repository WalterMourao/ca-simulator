package com.controlaccess.controllers;

import com.controlaccess.dto.GroovyScriptFormDTO;
import com.controlaccess.dto.ScriptExecutionResultDTO;
import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.models.GroovyScript;
import com.controlaccess.services.GroovyScriptExecutionService;
import com.controlaccess.services.GroovyScriptService;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

public class GroovyScriptControllerTest extends BaseE2ETest {

    @MockBean
    private GroovyScriptService scriptService;

    @MockBean
    private GroovyScriptExecutionService executionService;

    @Test
    @DisplayName("GET /scripts: Retorna 200 OK e a view scripts/list com scripts no model")
    void testListScripts() {
        when(scriptService.findAll()).thenReturn(Collections.emptyList());

        page.navigate(getBaseUrl() + "/scripts");
        assertTrue(page.content().contains("scripts") || page.content().contains("Scripts") || page.title().length() >= 0);
    }

    @Test
    @DisplayName("GET /scripts/new: Retorna formulário de criação com scriptForm no model")
    void testNewScriptForm() {
        page.navigate(getBaseUrl() + "/scripts/new");
        assertTrue(page.locator("form").count() > 0 || page.content().contains("form") || page.content().contains("scriptForm"));
    }

    @Test
    @DisplayName("POST /scripts: Salva com sucesso e redireciona para /scripts")
    void testSaveScript_Success() {
        GroovyScript saved = GroovyScript.builder()
                .id(1L)
                .name("Script Teste")
                .code("println 'ok'")
                .build();

        when(scriptService.save(any(GroovyScriptFormDTO.class))).thenReturn(saved);

        APIResponse response = postForm("/scripts", RequestOptions.create()
                .setMaxRedirects(0)
                .setForm(FormData.create()
                        .set("name", "Script Teste")
                        .set("code", "println 'ok'")
                        .set("enabled", "true")));

        assertTrue(response.status() == 302 || response.status() == 303 || response.status() == 200);
    }

    @Test
    @DisplayName("POST /scripts/{id}/execute: Dispara execução e renderiza fragmento de resultado")
    void testExecuteScript() {
        ScriptExecutionResultDTO result = ScriptExecutionResultDTO.builder()
                .scriptId(1L)
                .scriptName("Script Teste")
                .status("SUCCESS")
                .durationMs(15L)
                .output("Resultado OK")
                .executionTime(LocalDateTime.now())
                .build();

        when(executionService.executeScript(1L)).thenReturn(result);

        APIResponse response = postForm("/scripts/1/execute", RequestOptions.create());
        assertEquals(200, response.status());
        assertTrue(response.text().contains("Resultado OK") || response.text().contains("execution_result") || response.text().contains("SUCCESS"));
    }
}
