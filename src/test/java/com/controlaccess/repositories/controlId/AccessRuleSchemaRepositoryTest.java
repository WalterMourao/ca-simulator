package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.controlId.AccessRule;
import com.controlaccess.services.EquipmentSchemaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class AccessRuleSchemaRepositoryTest {

    @Autowired
    private AccessRuleSchemaRepository accessRuleSchemaRepository;

    @Autowired
    private EquipmentSchemaService equipmentSchemaService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(890L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.FACIAL_READER);
        equipment.setName("Control iD Test Rules");
        equipment.setPort(9890);

        equipmentSchemaService.createSchemaForEquipment(equipment);
    }

    @AfterEach
    void tearDown() {
        equipmentSchemaService.dropSchemaForEquipment(equipment);
    }

    @Test
    @DisplayName("Caminho feliz: Deve criar, buscar, atualizar e deletar regra de acesso no schema qualificado")
    void testAccessRuleCrudLifecycle() {
        AccessRule rule = AccessRule.builder()
                .name("Acesso Horário Comercial")
                .type(0)
                .priority(1)
                .apiPayload("{\"description\":\"Comercial 08h as 18h\"}")
                .build();

        AccessRule saved = accessRuleSchemaRepository.save(equipment, rule);
        assertNotNull(saved.getId(), "ID deve ser gerado após inserção");
        assertEquals("Acesso Horário Comercial", saved.getName());
        assertEquals(0, saved.getType());
        assertEquals(1, saved.getPriority());

        Optional<AccessRule> found = accessRuleSchemaRepository.findById(equipment, saved.getId());
        assertTrue(found.isPresent());
        assertEquals("Acesso Horário Comercial", found.get().getName());

        saved.setName("Acesso Total Comercial");
        saved.setPriority(2);
        accessRuleSchemaRepository.save(equipment, saved);

        Optional<AccessRule> updated = accessRuleSchemaRepository.findById(equipment, saved.getId());
        assertTrue(updated.isPresent());
        assertEquals("Acesso Total Comercial", updated.get().getName());
        assertEquals(2, updated.get().getPriority());

        List<AccessRule> all = accessRuleSchemaRepository.findAll(equipment);
        assertFalse(all.isEmpty());

        accessRuleSchemaRepository.deleteById(equipment, saved.getId());
        assertFalse(accessRuleSchemaRepository.existsById(equipment, saved.getId()));
    }

    @Test
    @DisplayName("Exceção 1: Lança exceção ao buscar com equipamento nulo")
    void testFindAllWithNullEquipment() {
        assertThrows(RuntimeException.class, () -> accessRuleSchemaRepository.findAll(null));
    }

    @Test
    @DisplayName("Exceção 2: Lança exceção ao salvar com parâmetros nulos ou nome vazio")
    void testSaveWithInvalidParams() {
        assertThrows(RuntimeException.class, () -> accessRuleSchemaRepository.save(null, new AccessRule()));
        assertThrows(RuntimeException.class, () -> accessRuleSchemaRepository.save(equipment, null));
        AccessRule invalidRule = AccessRule.builder().name("").build();
        assertThrows(RuntimeException.class, () -> accessRuleSchemaRepository.save(equipment, invalidRule));
    }

    @Test
    @DisplayName("Exceção 3: Lança exceção ao deletar com id nulo")
    void testDeleteWithNullId() {
        assertThrows(RuntimeException.class, () -> accessRuleSchemaRepository.deleteById(equipment, null));
    }
}
