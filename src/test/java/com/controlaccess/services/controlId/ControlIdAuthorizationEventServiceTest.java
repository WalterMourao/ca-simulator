package com.controlaccess.services.controlId;

import com.controlaccess.dto.controlid.ControlIdActionRequestDTO;
import com.controlaccess.dto.controlid.ControlIdRemoteUserAuthorizationDTO;
import com.controlaccess.models.AccessLog;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.controlId.User;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.controlId.UserSchemaRepository;
import com.controlaccess.services.AccessLogService;
import com.controlaccess.services.EquipmentStateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ControlIdAuthorizationEventServiceTest {

    @Mock
    private EquipmentRepository equipmentRepository;

    @Mock
    private UserSchemaRepository userSchemaRepository;

    @Mock
    private EquipmentStateService equipmentStateService;

    @Mock
    private AccessLogService accessLogService;

    @InjectMocks
    private ControlIdAuthorizationEventService service;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(10L);
        equipment.setName("Catraca Principal");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.TURNSTILE);
        equipment.setActive(true);
    }

    @Test
    @DisplayName("US1 - Caminho Feliz: Disparo por DTO completo executa ação de porta e registra log")
    void testTriggerAuthorizationByDtoSuccess() {
        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(equipment));

        ControlIdRemoteUserAuthorizationDTO dto = ControlIdRemoteUserAuthorizationDTO.builder()
                .event(7)
                .userId(1L)
                .userName("Brian Cox")
                .userImage(false)
                .portalId(1)
                .actions(List.of(
                        ControlIdActionRequestDTO.ActionItem.builder()
                                .action("door")
                                .parameters("door=1")
                                .build()
                ))
                .build();

        service.triggerAuthorization(10L, dto);

        verify(equipmentStateService).setDoorState(10L, 1, true);

        ArgumentCaptor<AccessLog> logCaptor = ArgumentCaptor.forClass(AccessLog.class);
        verify(accessLogService).save(logCaptor.capture());
        AccessLog capturedLog = logCaptor.getValue();
        assertEquals("Brian Cox", capturedLog.getPersonName());
        assertEquals("ACESSO CONCEDIDO", capturedLog.getStatus());
        assertEquals(equipment, capturedLog.getEquipment());
    }

    @Test
    @DisplayName("US1 - Caminho Feliz: Disparo por DTO com evento de acesso negado (sem ações de abertura)")
    void testTriggerAuthorizationAccessDenied() {
        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(equipment));

        ControlIdRemoteUserAuthorizationDTO dto = ControlIdRemoteUserAuthorizationDTO.builder()
                .event(6)
                .userId(2L)
                .userName("Desconhecido")
                .actions(null)
                .build();

        service.triggerAuthorization(10L, dto);

        verifyNoInteractions(equipmentStateService);

        ArgumentCaptor<AccessLog> logCaptor = ArgumentCaptor.forClass(AccessLog.class);
        verify(accessLogService).save(logCaptor.capture());
        assertEquals("ACESSO NEGADO", logCaptor.getValue().getStatus());
    }

    @Test
    @DisplayName("US1 - Exceção 1: Equipamento inexistente lança IllegalArgumentException")
    void testTriggerAuthorizationEquipmentNotFound() {
        when(equipmentRepository.findById(99L)).thenReturn(Optional.empty());

        ControlIdRemoteUserAuthorizationDTO dto = ControlIdRemoteUserAuthorizationDTO.builder()
                .event(7)
                .build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.triggerAuthorization(99L, dto));
        assertTrue(ex.getMessage().contains("Equipment not found"));
    }

    @Test
    @DisplayName("US1 - Exceção 2: DTO nulo ou evento nulo lança IllegalArgumentException")
    void testTriggerAuthorizationNullDtoOrEvent() {
        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(equipment));

        assertThrows(IllegalArgumentException.class, () -> service.triggerAuthorization(10L, null));

        ControlIdRemoteUserAuthorizationDTO dtoWithoutEvent = new ControlIdRemoteUserAuthorizationDTO();
        assertThrows(IllegalArgumentException.class, () -> service.triggerAuthorization(10L, dtoWithoutEvent));
    }

    @Test
    @DisplayName("US2 - Caminho Feliz: Disparo por ID de usuário resolve nome e aciona autorização padrão")
    void testTriggerAuthorizationByUserIdSuccess() {
        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(equipment));

        User user = new User();
        user.setId(42L);
        user.setName("Maria Silva");
        when(userSchemaRepository.findById(equipment, 42L)).thenReturn(Optional.of(user));

        service.triggerAuthorizationByUserId(10L, 42L);

        verify(equipmentStateService).setDoorState(10L, 1, true);

        ArgumentCaptor<AccessLog> logCaptor = ArgumentCaptor.forClass(AccessLog.class);
        verify(accessLogService).save(logCaptor.capture());
        assertEquals("Maria Silva", logCaptor.getValue().getPersonName());
        assertEquals("ACESSO CONCEDIDO", logCaptor.getValue().getStatus());
    }

    @Test
    @DisplayName("US2 - Exceção: Disparo por ID de usuário inexistente lança IllegalArgumentException")
    void testTriggerAuthorizationByUserIdNotFound() {
        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(equipment));
        when(userSchemaRepository.findById(equipment, 999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.triggerAuthorizationByUserId(10L, 999L));
        assertTrue(ex.getMessage().contains("User not found with ID 999"));
    }

    @Test
    @DisplayName("US3 - Caminho Feliz: Disparo por Nome seleciona o primeiro usuário encontrado")
    void testTriggerAuthorizationByUserNameSuccess() {
        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(equipment));

        User firstUser = new User();
        firstUser.setId(101L);
        firstUser.setName("Carlos Souza");

        when(userSchemaRepository.findFirstByName(equipment, "Carlos Souza")).thenReturn(Optional.of(firstUser));

        service.triggerAuthorizationByUserName(10L, "Carlos Souza");

        verify(equipmentStateService).setDoorState(10L, 1, true);

        ArgumentCaptor<AccessLog> logCaptor = ArgumentCaptor.forClass(AccessLog.class);
        verify(accessLogService).save(logCaptor.capture());
        assertEquals("Carlos Souza", logCaptor.getValue().getPersonName());
    }

    @Test
    @DisplayName("US3 - Exceção: Disparo por Nome inexistente ou vazio lança IllegalArgumentException")
    void testTriggerAuthorizationByUserNameNotFound() {
        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(equipment));
        when(userSchemaRepository.findFirstByName(equipment, "Inexistente")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.triggerAuthorizationByUserName(10L, "Inexistente"));
        assertThrows(IllegalArgumentException.class,
                () -> service.triggerAuthorizationByUserName(10L, "   "));
    }
}
