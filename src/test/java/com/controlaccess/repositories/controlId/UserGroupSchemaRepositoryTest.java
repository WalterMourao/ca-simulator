package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.controlId.Group;
import com.controlaccess.models.controlId.User;
import com.controlaccess.models.controlId.UserGroup;
import com.controlaccess.services.EquipmentSchemaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class UserGroupSchemaRepositoryTest {

    @Autowired
    private UserGroupSchemaRepository userGroupSchemaRepository;

    @Autowired
    private GroupSchemaRepository groupSchemaRepository;

    @Autowired
    private UserSchemaRepository userSchemaRepository;

    @Autowired
    private EquipmentSchemaService equipmentSchemaService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(881L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.FACIAL_READER);
        equipment.setName("Control iD UG Test");
        equipment.setPort(9881);

        equipmentSchemaService.createSchemaForEquipment(equipment);
    }

    @AfterEach
    void tearDown() {
        equipmentSchemaService.dropSchemaForEquipment(equipment);
    }

    @Test
    @DisplayName("Caminho feliz: Deve associar usuário a grupo, listar usuários do grupo e desassociar")
    void testUserGroupLifecycle() {
        User user = User.builder().name("Alice Silva").document("111222").apiPayload("{}").build();
        User savedUser = userSchemaRepository.save(equipment, user);

        Group group = Group.builder().name("TI").apiPayload("{}").build();
        Group savedGroup = groupSchemaRepository.save(equipment, group);

        UserGroup ug = userGroupSchemaRepository.add(equipment, savedUser.getId(), savedGroup.getId());
        assertNotNull(ug.getId());
        assertEquals(savedUser.getId(), ug.getUserId());
        assertEquals(savedGroup.getId(), ug.getGroupId());

        assertTrue(userGroupSchemaRepository.exists(equipment, savedUser.getId(), savedGroup.getId()));

        List<User> usersInGroup = userGroupSchemaRepository.findUsersByGroupId(equipment, savedGroup.getId());
        assertEquals(1, usersInGroup.size());
        assertEquals("Alice Silva", usersInGroup.get(0).getName());

        List<UserGroup> ugsByGroup = userGroupSchemaRepository.findByGroupId(equipment, savedGroup.getId());
        assertEquals(1, ugsByGroup.size());

        List<UserGroup> ugsByUser = userGroupSchemaRepository.findByUserId(equipment, savedUser.getId());
        assertEquals(1, ugsByUser.size());

        userGroupSchemaRepository.remove(equipment, savedUser.getId(), savedGroup.getId());
        assertFalse(userGroupSchemaRepository.exists(equipment, savedUser.getId(), savedGroup.getId()));
    }

    @Test
    @DisplayName("Exceção 1: Lança exceção ao passar equipamento nulo para add")
    void testAddWithNullEquipment() {
        assertThrows(RuntimeException.class, () -> userGroupSchemaRepository.add(null, 1L, 1L));
    }

    @Test
    @DisplayName("Exceção 2: Lança exceção ao passar IDs nulos")
    void testAddWithNullIds() {
        assertThrows(RuntimeException.class, () -> userGroupSchemaRepository.add(equipment, null, 1L));
        assertThrows(RuntimeException.class, () -> userGroupSchemaRepository.add(equipment, 1L, null));
    }

    @Test
    @DisplayName("Exceção 3: Lança exceção ao buscar usuários por groupId nulo")
    void testFindUsersByNullGroupId() {
        assertThrows(RuntimeException.class, () -> userGroupSchemaRepository.findUsersByGroupId(equipment, null));
    }
}
