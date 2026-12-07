package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.controlId.AccessRule;
import com.controlaccess.models.controlId.Group;
import com.controlaccess.models.controlId.GroupAccessRule;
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
public class GroupAccessRuleSchemaRepositoryTest {

    @Autowired
    private GroupAccessRuleSchemaRepository groupAccessRuleSchemaRepository;

    @Autowired
    private GroupSchemaRepository groupSchemaRepository;

    @Autowired
    private AccessRuleSchemaRepository accessRuleSchemaRepository;

    @Autowired
    private EquipmentSchemaService equipmentSchemaService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(891L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.FACIAL_READER);
        equipment.setName("Control iD GAR Test");
        equipment.setPort(9891);

        equipmentSchemaService.createSchemaForEquipment(equipment);
    }

    @AfterEach
    void tearDown() {
        equipmentSchemaService.dropSchemaForEquipment(equipment);
    }

    @Test
    @DisplayName("Caminho feliz: Deve associar grupo a regra, listar ambos os lados e desassociar")
    void testGroupAccessRuleLifecycle() {
        Group group = Group.builder().name("Engenharia").apiPayload("{}").build();
        Group savedGroup = groupSchemaRepository.save(equipment, group);

        AccessRule rule = AccessRule.builder().name("Regra Lab").type(0).priority(1).apiPayload("{}").build();
        AccessRule savedRule = accessRuleSchemaRepository.save(equipment, rule);

        GroupAccessRule gar = groupAccessRuleSchemaRepository.add(equipment, savedGroup.getId(), savedRule.getId());
        assertNotNull(gar.getId());
        assertEquals(savedGroup.getId(), gar.getGroupId());
        assertEquals(savedRule.getId(), gar.getAccessRuleId());

        assertTrue(groupAccessRuleSchemaRepository.exists(equipment, savedGroup.getId(), savedRule.getId()));

        List<AccessRule> rulesInGroup = groupAccessRuleSchemaRepository.findAccessRulesByGroupId(equipment, savedGroup.getId());
        assertEquals(1, rulesInGroup.size());
        assertEquals("Regra Lab", rulesInGroup.get(0).getName());

        List<Group> groupsInRule = groupAccessRuleSchemaRepository.findGroupsByAccessRuleId(equipment, savedRule.getId());
        assertEquals(1, groupsInRule.size());
        assertEquals("Engenharia", groupsInRule.get(0).getName());

        List<GroupAccessRule> garsByGroup = groupAccessRuleSchemaRepository.findByGroupId(equipment, savedGroup.getId());
        assertEquals(1, garsByGroup.size());

        List<GroupAccessRule> garsByRule = groupAccessRuleSchemaRepository.findByAccessRuleId(equipment, savedRule.getId());
        assertEquals(1, garsByRule.size());

        groupAccessRuleSchemaRepository.remove(equipment, savedGroup.getId(), savedRule.getId());
        assertFalse(groupAccessRuleSchemaRepository.exists(equipment, savedGroup.getId(), savedRule.getId()));
    }

    @Test
    @DisplayName("Exceção 1: Lança exceção ao passar equipamento nulo para add")
    void testAddWithNullEquipment() {
        assertThrows(RuntimeException.class, () -> groupAccessRuleSchemaRepository.add(null, 1L, 1L));
    }

    @Test
    @DisplayName("Exceção 2: Lança exceção ao passar IDs nulos")
    void testAddWithNullIds() {
        assertThrows(RuntimeException.class, () -> groupAccessRuleSchemaRepository.add(equipment, null, 1L));
        assertThrows(RuntimeException.class, () -> groupAccessRuleSchemaRepository.add(equipment, 1L, null));
    }

    @Test
    @DisplayName("Exceção 3: Lança exceção ao buscar regras por groupId nulo")
    void testFindAccessRulesByNullGroupId() {
        assertThrows(RuntimeException.class, () -> groupAccessRuleSchemaRepository.findAccessRulesByGroupId(equipment, null));
    }
}
