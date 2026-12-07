package com.controlaccess.services.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.controlId.AccessRule;
import com.controlaccess.models.controlId.Group;
import com.controlaccess.models.controlId.User;
import com.controlaccess.repositories.controlId.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ControlIdObjectSyncHelperTest {

    @Mock
    private UserSchemaRepository userSchemaRepository;

    @Mock
    private GroupSchemaRepository groupSchemaRepository;

    @Mock
    private UserGroupSchemaRepository userGroupSchemaRepository;

    @Mock
    private AccessRuleSchemaRepository accessRuleSchemaRepository;

    @Mock
    private GroupAccessRuleSchemaRepository groupAccessRuleSchemaRepository;

    private ControlIdObjectSyncHelper syncHelper;
    private Equipment equipment;

    @BeforeEach
    void setUp() {
        syncHelper = new ControlIdObjectSyncHelper(
                userSchemaRepository,
                groupSchemaRepository,
                userGroupSchemaRepository,
                accessRuleSchemaRepository,
                groupAccessRuleSchemaRepository
        );

        equipment = new Equipment();
        equipment.setId(1L);
        equipment.setName("Control iD Sim");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
    }

    @Test
    @DisplayName("Deve sincronizar criação/atualização de usuário legado")
    void testSyncLegacyEntityUser() {
        Map<String, Object> map = Map.of("name", "Walter White", "registration", "12345");
        syncHelper.syncLegacyEntity(equipment, "users", map, 10L, "{\"name\":\"Walter White\"}");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userSchemaRepository).save(eq(equipment), captor.capture());

        User saved = captor.getValue();
        assertEquals(10L, saved.getId());
        assertEquals("Walter White", saved.getName());
        assertEquals("12345", saved.getDocument());
    }

    @Test
    @DisplayName("Deve sincronizar criação/atualização de grupo legado")
    void testSyncLegacyEntityGroup() {
        Map<String, Object> map = Map.of("name", "Administradores");
        syncHelper.syncLegacyEntity(equipment, "groups", map, 20L, "{\"name\":\"Administradores\"}");

        ArgumentCaptor<Group> captor = ArgumentCaptor.forClass(Group.class);
        verify(groupSchemaRepository).save(eq(equipment), captor.capture());

        Group saved = captor.getValue();
        assertEquals(20L, saved.getId());
        assertEquals("Administradores", saved.getName());
    }

    @Test
    @DisplayName("Deve sincronizar user_group legado")
    void testSyncLegacyEntityUserGroup() {
        Map<String, Object> map = Map.of("user_id", 10, "group_id", 20);
        syncHelper.syncLegacyEntity(equipment, "user_groups", map, 30L, "{}");

        verify(userGroupSchemaRepository).add(equipment, 10L, 20L);
    }

    @Test
    @DisplayName("Deve sincronizar access_rule legado")
    void testSyncLegacyEntityAccessRule() {
        Map<String, Object> map = Map.of("name", "Regra Geral", "type", 1, "priority", 5);
        syncHelper.syncLegacyEntity(equipment, "access_rules", map, 40L, "{}");

        ArgumentCaptor<AccessRule> captor = ArgumentCaptor.forClass(AccessRule.class);
        verify(accessRuleSchemaRepository).save(eq(equipment), captor.capture());

        AccessRule saved = captor.getValue();
        assertEquals(40L, saved.getId());
        assertEquals("Regra Geral", saved.getName());
        assertEquals(1, saved.getType());
        assertEquals(5, saved.getPriority());
    }

    @Test
    @DisplayName("Deve sincronizar exclusão de usuário, grupo e regra")
    void testSyncLegacyDelete() {
        syncHelper.syncLegacyDelete(equipment, "users", 10L);
        verify(userSchemaRepository).deleteById(equipment, 10L);

        syncHelper.syncLegacyDelete(equipment, "groups", 20L);
        verify(groupSchemaRepository).deleteById(equipment, 20L);

        syncHelper.syncLegacyDelete(equipment, "access_rules", 30L);
        verify(accessRuleSchemaRepository).deleteById(equipment, 30L);
    }

    @Test
    @DisplayName("Exceções em repositórios não devem quebrar o fluxo de sincronização")
    void testExceptionResilience() {
        doThrow(new RuntimeException("DB error")).when(userSchemaRepository).deleteById(any(), any());
        assertDoesNotThrow(() -> syncHelper.syncLegacyDelete(equipment, "users", 10L));

        doThrow(new RuntimeException("Save error")).when(userSchemaRepository).save(any(), any());
        assertDoesNotThrow(() -> syncHelper.syncLegacyEntity(equipment, "users", Map.of("name", "Test"), 1L, "{}"));
    }
}
