package com.controlaccess.controllers;

import com.controlaccess.e2e.BaseE2ETest;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.controlId.User;
import com.controlaccess.repositories.controlId.UserSchemaRepository;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.EquipmentStateService;
import com.controlaccess.services.controlId.ControlIdAuthorizationEventService;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class EquipmentControllerRemoteAuthTest extends BaseE2ETest {

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private EquipmentStateService equipmentStateService;

    @MockBean
    private UserSchemaRepository userSchemaRepository;

    @MockBean
    private ControlIdAuthorizationEventService authorizationEventService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(1L);
        equipment.setName("Catraca Teste");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.TURNSTILE);
        equipment.setPort(8080);
        equipment.setActive(true);

        when(equipmentService.findById(1L)).thenReturn(equipment);
    }

    @Test
    @DisplayName("US4 - GET /equipment/{id}/remote-auth retorna fragmento do modal de disparo")
    void testViewRemoteAuthModal() {
        APIResponse response = get("/equipment/1/remote-auth");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("modal") || response.text().contains("remoteAuth") || response.text().contains("Catraca Teste"));
    }

    @Test
    @DisplayName("US4 - GET /equipment/{id}/users/autocomplete retorna sugestões de usuários")
    void testAutocompleteUsers() {
        User u1 = new User();
        u1.setId(10L);
        u1.setName("Brian Cox");

        when(userSchemaRepository.searchByNameLike(equipment, "Brian", 10)).thenReturn(List.of(u1));

        APIResponse response = get("/equipment/1/users/autocomplete?query=Brian");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("Brian Cox"));
    }

    @Test
    @DisplayName("US4 - POST /equipment/{id}/remote-auth no modo USER_NAME dispara evento por nome")
    void testTriggerRemoteAuthByName() {
        APIResponse response = postForm("/equipment/1/remote-auth", RequestOptions.create()
                .setForm(FormData.create()
                        .set("mode", "USER_NAME")
                        .set("userName", "Brian Cox")));

        assertEquals(200, response.status());
        verify(authorizationEventService).triggerAuthorizationByUserName(1L, "Brian Cox");
    }

    @Test
    @DisplayName("US4 - POST /equipment/{id}/remote-auth no modo USER_ID dispara evento por ID")
    void testTriggerRemoteAuthById() {
        APIResponse response = postForm("/equipment/1/remote-auth", RequestOptions.create()
                .setForm(FormData.create()
                        .set("mode", "USER_ID")
                        .set("userId", "42")));

        assertEquals(200, response.status());
        verify(authorizationEventService).triggerAuthorizationByUserId(1L, 42L);
    }

    @Test
    @DisplayName("US4 - POST /equipment/{id}/remote-auth no modo JSON dispara evento via DTO")
    void testTriggerRemoteAuthByJson() {
        String json = """
                {"event": 7, "user_id": 1, "user_name": "Teste", "actions": [{"action":"door","parameters":"door=1"}]}
                """;

        APIResponse response = postForm("/equipment/1/remote-auth", RequestOptions.create()
                .setForm(FormData.create()
                        .set("mode", "JSON")
                        .set("jsonPayload", json)));

        assertEquals(200, response.status());
        verify(authorizationEventService).triggerAuthorization(eq(1L), any());
    }

    @Test
    @DisplayName("US4 - POST /equipment/{id}/remote-auth com erro no serviço retorna fragmento feedbackError")
    void testTriggerRemoteAuthError() {
        doThrow(new IllegalArgumentException("Usuário não encontrado"))
                .when(authorizationEventService).triggerAuthorizationByUserName(eq(1L), any());

        APIResponse response = postForm("/equipment/1/remote-auth", RequestOptions.create()
                .setForm(FormData.create()
                        .set("mode", "USER_NAME")
                        .set("userName", "Inexistente")));

        assertEquals(200, response.status());
        assertTrue(response.text().contains("Usuário não encontrado"));
    }
}
