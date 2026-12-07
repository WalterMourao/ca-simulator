package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.controlId.Group;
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
public class GroupSchemaRepositoryTest {

    @Autowired
    private GroupSchemaRepository groupSchemaRepository;

    @Autowired
    private EquipmentSchemaService equipmentSchemaService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(880L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.FACIAL_READER);
        equipment.setName("Control iD Test Groups");
        equipment.setPort(9880);

        equipmentSchemaService.createSchemaForEquipment(equipment);
    }

    @AfterEach
    void tearDown() {
        equipmentSchemaService.dropSchemaForEquipment(equipment);
    }

    @Test
    @DisplayName("Caminho feliz: Deve criar, buscar, atualizar e deletar grupo no schema qualificado")
    void testGroupCrudLifecycle() {
        Group group = Group.builder()
                .name("Diretoria")
                .apiPayload("{\"description\":\"Grupo VIP\"}")
                .build();

        Group saved = groupSchemaRepository.save(equipment, group);
        assertNotNull(saved.getId(), "ID deve ser gerado após inserção");
        assertEquals("Diretoria", saved.getName());

        Optional<Group> found = groupSchemaRepository.findById(equipment, saved.getId());
        assertTrue(found.isPresent());
        assertEquals("Diretoria", found.get().getName());

        saved.setName("Diretoria Executiva");
        groupSchemaRepository.save(equipment, saved);

        Optional<Group> updated = groupSchemaRepository.findById(equipment, saved.getId());
        assertTrue(updated.isPresent());
        assertEquals("Diretoria Executiva", updated.get().getName());

        List<Group> all = groupSchemaRepository.findAll(equipment);
        assertFalse(all.isEmpty());

        groupSchemaRepository.deleteById(equipment, saved.getId());
        assertFalse(groupSchemaRepository.existsById(equipment, saved.getId()));
    }

    @Test
    @DisplayName("Exceção 1: Lança exceção ao buscar com equipamento nulo")
    void testFindAllWithNullEquipment() {
        assertThrows(RuntimeException.class, () -> groupSchemaRepository.findAll(null));
    }

    @Test
    @DisplayName("Exceção 2: Lança exceção ao salvar com parâmetros nulos")
    void testSaveWithNullParams() {
        assertThrows(RuntimeException.class, () -> groupSchemaRepository.save(null, new Group()));
        assertThrows(RuntimeException.class, () -> groupSchemaRepository.save(equipment, null));
    }

    @Test
    @DisplayName("Exceção 3: Lança exceção ao deletar com id nulo")
    void testDeleteWithNullId() {
        assertThrows(RuntimeException.class, () -> groupSchemaRepository.deleteById(equipment, null));
    }
}
