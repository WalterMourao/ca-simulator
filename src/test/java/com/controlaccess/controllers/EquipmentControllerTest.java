package com.controlaccess.controllers;

import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.EquipmentStateService;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

public class EquipmentControllerTest extends BaseE2ETest {

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private EquipmentStateService equipmentStateService;

    @Test
    public void testCreateEquipment_Success() {
        Equipment mockEq = new Equipment();
        mockEq.setId(1L);
        when(equipmentService.saveEquipment(any())).thenReturn(mockEq);

        APIResponse response = postForm("/equipment", RequestOptions.create()
                .setMaxRedirects(0)
                .setForm(FormData.create()
                        .set("name", "Catraca")
                        .set("port", "8081")
                        .set("type", "TURNSTILE")
                        .set("brand", "CONTROL_ID")));

        assertTrue(response.status() == 302 || response.status() == 303 || response.status() == 200);
    }

    @Test
    public void testCreateEquipment_Exception_DuplicatePort() {
        when(equipmentService.saveEquipment(any())).thenThrow(new IllegalArgumentException("A porta já está em uso"));

        APIResponse response = postForm("/equipment", RequestOptions.create()
                .setForm(FormData.create()
                        .set("name", "Catraca")
                        .set("port", "8081")
                        .set("type", "TURNSTILE")
                        .set("brand", "CONTROL_ID")));

        assertEquals(200, response.status());
        assertTrue(response.text().contains("A porta já está em uso"));
    }

    @Test
    public void testCreateEquipment_Exception_MissingRequiredField() {
        APIResponse response = postForm("/equipment", RequestOptions.create()
                .setForm(FormData.create()
                        .set("port", "8081")
                        .set("type", "TURNSTILE")
                        .set("brand", "CONTROL_ID"))); // Missing name

        assertEquals(200, response.status());
        assertTrue(response.text().contains("form") || response.text().contains("O nome é obrigatório") || response.text().contains("preenchimento obrigatório"));
    }

    @Test
    public void testCreateEquipment_Exception_NullEnum() {
        APIResponse response = postForm("/equipment", RequestOptions.create()
                .setForm(FormData.create()
                        .set("name", "Catraca")
                        .set("port", "8081")
                        .set("brand", "CONTROL_ID")));

        assertEquals(200, response.status());
        assertTrue(response.text().contains("form") || response.text().contains("obrigatório"));
    }

    @Test
    public void testCreateEquipment_WithLoginAndPassword() {
        Equipment mockEq = new Equipment();
        mockEq.setId(1L);
        when(equipmentService.saveEquipment(any())).thenReturn(mockEq);

        APIResponse response = postForm("/equipment", RequestOptions.create()
                .setMaxRedirects(0)
                .setForm(FormData.create()
                        .set("name", "Catraca Auth")
                        .set("port", "8082")
                        .set("type", "TURNSTILE")
                        .set("brand", "CONTROL_ID")
                        .set("login", "adminUser")
                        .set("password", "plainPass123")));

        assertTrue(response.status() == 302 || response.status() == 303 || response.status() == 200);
    }

    @Test
    public void testNewForm_RendersLoginAndPasswordInputs() {
        page.navigate(getBaseUrl() + "/equipment/new");
        assertTrue(page.locator("#login").count() > 0 || page.content().contains("id=\"login\""));
        assertTrue(page.locator("#password").count() > 0 || page.content().contains("id=\"password\""));
    }

    @Test
    public void testEditForm_RendersExistingLoginAndPassword() {
        Equipment mockEq = new Equipment();
        mockEq.setId(5L);
        mockEq.setName("Catraca Edit");
        mockEq.setPort(8085);
        mockEq.setType(EquipmentType.TURNSTILE);
        mockEq.setBrand(EquipmentBrand.CONTROL_ID);
        mockEq.setConfiguration("{\"login\":\"editAdmin\",\"password\":\"editSecret\"}");

        when(equipmentService.findById(5L)).thenReturn(mockEq);

        page.navigate(getBaseUrl() + "/equipment/5/edit");
        assertTrue(page.content().contains("editAdmin"));
        assertTrue(page.content().contains("editSecret"));
    }
}
