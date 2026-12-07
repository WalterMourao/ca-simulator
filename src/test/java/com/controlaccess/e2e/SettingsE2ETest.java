package com.controlaccess.e2e;

import org.junit.jupiter.api.Test;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public class SettingsE2ETest extends BaseE2ETest {

    @Test
    void testSettingsHappyPath() {
        page.navigate("http://localhost:" + port + "/settings");
        assertThat(page).hasTitle("Configurações - Simulator CA");
        
        page.fill("input[name='maxThreads']", "10");
        page.click("button[type='submit']");
        
        assertThat(page.locator(".bg-green-100")).hasText("Configuração salva com sucesso.");
        assertThat(page.locator("input[name='maxThreads']")).hasValue("10");
    }

    @Test
    void testSettingsInvalidValue() {
        page.navigate("http://localhost:" + port + "/settings");
        page.evaluate("document.querySelector(\"input[name='maxThreads']\").removeAttribute('min')");
        page.fill("input[name='maxThreads']", "0");
        page.click("button[type='submit']");
        
        assertThat(page.locator(".bg-red-100")).hasText("O valor deve ser maior que zero.");
    }
    
    @Test
    void testSettingsNonIntegerValue() {
        page.navigate("http://localhost:" + port + "/settings");
        page.evaluate("document.querySelector(\"input[name='maxThreads']\").type = 'text'");
        page.fill("input[name='maxThreads']", "abc");
        page.click("button[type='submit']");
        
        assertThat(page.locator(".bg-red-100")).hasText("Valor inválido para maxThreads.");
    }

    @Test
    void testSettingsMissingField() {
        page.navigate("http://localhost:" + port + "/settings");
        page.evaluate("document.querySelector(\"input[name='maxThreads']\").removeAttribute('required')");
        page.fill("input[name='maxThreads']", "");
        page.click("button[type='submit']");
        
        assertThat(page.locator(".bg-red-100")).hasText("Valor inválido para maxThreads.");
    }
}
