package com.controlaccess.controllers.controlId;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


import com.controlaccess.dto.controlid.ControlIdActionRequestDTO;
import com.controlaccess.dto.controlid.ControlIdRemoteUserAuthorizationDTO;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.controlId.ControlIdAuthorizationEventService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class ControlIdRemoteUserAuthorizationControllerTest extends com.controlaccess.e2e.BaseE2ETest {

    
    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private SimulationEngineService simulationEngineService;

    @MockBean
    private ControlIdAuthorizationEventService authorizationEventService;

    @MockBean
    private com.controlaccess.services.controlId.ControlIdSessionManager sessionManager;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(10L);
        equipment.setName("Leitor Facial iDFace");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.FACIAL_READER);
        equipment.setActive(true);

        when(sessionManager.isValidSession(any(), any())).thenReturn(true);
        when(equipmentService.findById(10L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(10L)).thenReturn(true);
    }

    @Test
    @DisplayName("Caminho Feliz: POST /equipment/{id}/remote_user_authorization.fcgi retorna 200 OK sem body")
    void testRemoteUserAuthorizationSuccess() throws Exception {
        ControlIdRemoteUserAuthorizationDTO dto = ControlIdRemoteUserAuthorizationDTO.builder()
                .event(7)
                .userId(5L)
                .userName("Brian Greene")
                .userImage(false)
                .portalId(1)
                .actions(List.of(
                        ControlIdActionRequestDTO.ActionItem.builder()
                                .action("door")
                                .parameters("door=1")
                                .build()
                ))
                .build();

        APIResponse response = post("/equipment/10/remote_user_authorization.fcgi", objectMapper.writeValueAsString(dto));
        assertEquals(200, response.status());

        verify(authorizationEventService).triggerAuthorization(eq(10L), any(ControlIdRemoteUserAuthorizationDTO.class));
    }

    @Test
    @DisplayName("Exceção 1: POST sem body ou com event nulo retorna HTTP 400")
    void testRemoteUserAuthorizationMissingEvent() throws Exception {
        APIResponse response = post("/equipment/10/remote_user_authorization.fcgi", "{}");
        assertEquals(400, response.status());
        assertTrue(response.text().contains("event cannot be null or invalid"));

        verifyNoInteractions(authorizationEventService);
    }

    @Test
    @DisplayName("Exceção 2: POST para equipamento inativo/não rodando retorna HTTP 503")
    void testRemoteUserAuthorizationSimulationNotRunning() throws Exception {
        when(simulationEngineService.isRunning(10L)).thenReturn(false);

        ControlIdRemoteUserAuthorizationDTO dto = ControlIdRemoteUserAuthorizationDTO.builder()
                .event(7)
                .build();

        APIResponse response = post("/equipment/10/remote_user_authorization.fcgi", objectMapper.writeValueAsString(dto));
        assertEquals(503, response.status());

        verifyNoInteractions(authorizationEventService);
    }

    @Test
    @DisplayName("Exceção 3: Erro de negócio disparado pelo serviço retorna HTTP 400 com mensagem clara")
    void testRemoteUserAuthorizationServiceError() throws Exception {
        doThrow(new IllegalArgumentException("Falha de teste simulada"))
                .when(authorizationEventService).triggerAuthorization(eq(10L), any());

        ControlIdRemoteUserAuthorizationDTO dto = ControlIdRemoteUserAuthorizationDTO.builder()
                .event(7)
                .build();

        APIResponse response = post("/equipment/10/remote_user_authorization.fcgi", objectMapper.writeValueAsString(dto));
        assertEquals(400, response.status());
        assertTrue(response.text().contains("Falha de teste simulada"));
    }
}
