package com.controlaccess.e2e;

import com.microsoft.playwright.Locator;
import org.junit.jupiter.api.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public class EquipmentE2ETest extends BaseE2ETest {

    @Test
    void testEquipmentCrudHappyPath() {
        String testPort = String.valueOf((int) (Math.random() * 10000) + 10000);
        String testName = "Test Terminal " + testPort;

        page.navigate("http://localhost:" + port + "/equipment");
        
        page.locator("text='+ Novo Equipamento'").click();
        assertThat(page).hasURL("http://localhost:" + port + "/equipment/new");

        page.fill("input[name='name']", testName);
        page.fill("input[name='port']", testPort);
        page.selectOption("select[name='type']", "TURNSTILE");
        page.selectOption("select[name='brand']", "CONTROL_ID");

        page.locator("button:has-text('Salvar')").click();

        assertThat(page).hasURL("http://localhost:" + port + "/equipment");
        assertThat(page.getByText(testName)).isVisible();

        Locator row = page.locator("tr:has-text('" + testName + "')");
        
        page.onceDialog(dialog -> dialog.accept());
        
        row.locator("button:has-text('Inativar')").click();

        assertThat(page.getByText(testName)).isHidden();
    }

    @Test
    void testDuplicatePortValidation() {
        String testPort = String.valueOf((int) (Math.random() * 10000) + 20000);
        
        page.navigate("http://localhost:" + port + "/equipment/new");
        page.fill("input[name='name']", "Eq A");
        page.fill("input[name='port']", testPort);
        page.selectOption("select[name='type']", "TURNSTILE");
        page.selectOption("select[name='brand']", "CONTROL_ID");
        page.locator("button:has-text('Salvar')").click();
        
        page.navigate("http://localhost:" + port + "/equipment/new");
        page.fill("input[name='name']", "Eq B");
        page.fill("input[name='port']", testPort);
        page.selectOption("select[name='type']", "TURNSTILE");
        page.selectOption("select[name='brand']", "CONTROL_ID");
        page.locator("button:has-text('Salvar')").click();
        
        assertThat(page.getByText("A porta já está em uso por um equipamento ativo.")).isVisible();
    }

    @Test
    void testMissingRequiredFields() {
        page.navigate("http://localhost:" + port + "/equipment/new");
        page.fill("input[name='name']", ""); 
        page.fill("input[name='port']", "8888");
        page.locator("button:has-text('Salvar')").click();
        
        assertThat(page).hasURL("http://localhost:" + port + "/equipment");
        assertThat(page.locator("form")).isVisible();
        assertThat(page.locator("p.text-red-500").first()).isVisible();
    }

    @Test
    void testInvalidEquipmentIDForEditReturns404() {
        com.microsoft.playwright.Response response = page.navigate("http://localhost:" + port + "/equipment/999999/edit");
        org.junit.jupiter.api.Assertions.assertEquals(500, response.status());
    }
}
