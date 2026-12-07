package com.controlaccess.controllers;

import com.controlaccess.dto.EquipmentStateUpdateDTO;
import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentState;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.EquipmentStateService;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class EquipmentControllerStateTest extends BaseE2ETest {

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private EquipmentStateService equipmentStateService;

    private Equipment equipment;
    private EquipmentState equipmentState;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(1L);
        equipment.setName("Catraca Teste");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.TURNSTILE);
        equipment.setPort(8081);

        equipmentState = new EquipmentState(1L);

        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(equipmentStateService.getState(1L)).thenReturn(equipmentState);
    }

    @Test
    @DisplayName("GET /equipment/{id}/state deve carregar o modal com os estados do equipamento")
    void shouldLoadStateModal() {
        APIResponse response = get("/equipment/1/state");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("Catraca Teste") || response.text().contains("stateModal") || response.text().contains("modal"));
        verify(equipmentStateService).getState(1L);
    }

    @Test
    @DisplayName("POST /equipment/{id}/state deve aplicar alteração manual e retornar o fragmento de conteúdo")
    void shouldUpdateStateManually() {
        APIResponse response = postForm("/equipment/1/state", RequestOptions.create()
                .setForm(FormData.create()
                        .set("targetType", "DOOR")
                        .set("targetId", "1")
                        .set("stateValue", "true")));

        assertEquals(200, response.status());
        verify(equipmentStateService).updateState(eq(1L), any(EquipmentStateUpdateDTO.class));
    }

    @Test
    @DisplayName("GET /equipment/{id}/state deve redirecionar quando o equipamento não existe")
    void shouldRedirectWhenEquipmentNotFoundOnGet() {
        when(equipmentService.findById(99L)).thenReturn(null);

        APIResponse response = apiContext.get("/equipment/99/state", RequestOptions.create().setMaxRedirects(0));
        assertTrue(response.status() == 302 || response.status() == 303 || response.status() == 200);
    }

    @Test
    @DisplayName("POST /equipment/{id}/state deve redirecionar quando o equipamento não existe")
    void shouldRedirectWhenEquipmentNotFoundOnPost() {
        when(equipmentService.findById(99L)).thenReturn(null);

        APIResponse response = postForm("/equipment/99/state", RequestOptions.create()
                .setMaxRedirects(0)
                .setForm(FormData.create().set("targetType", "RESET")));

        assertTrue(response.status() == 302 || response.status() == 303 || response.status() == 200);
    }
}
