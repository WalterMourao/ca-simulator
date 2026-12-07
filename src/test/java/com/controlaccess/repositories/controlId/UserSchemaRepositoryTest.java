package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.controlId.User;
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
public class UserSchemaRepositoryTest {

    @Autowired
    private UserSchemaRepository userSchemaRepository;

    @Autowired
    private EquipmentSchemaService schemaService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(888L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setName("Control iD Test Schema");
        equipment.setType(EquipmentType.FACIAL_READER);
        equipment.setPort(9888);

        schemaService.createSchemaForEquipment(equipment);
    }

    @AfterEach
    void tearDown() {
        schemaService.dropSchemaForEquipment(equipment);
    }

    @Test
    @DisplayName("Caminho Feliz: Salvar, consultar, atualizar e excluir usuário no schema qualificado")
    void testUserCrudInQualifiedSchema() {
        User user = new User();
        user.setName("Carlos Silva");
        user.setDocument("12345678900");
        user.setApiPayload("{\"role\":\"admin\"}");

        User saved = userSchemaRepository.save(equipment, user);
        assertNotNull(saved.getId(), "ID deve ser gerado pelo banco");

        List<User> users = userSchemaRepository.findAll(equipment);
        assertFalse(users.isEmpty(), "Deve retornar usuários do schema");
        assertEquals("Carlos Silva", users.get(0).getName());

        Optional<User> found = userSchemaRepository.findById(equipment, saved.getId());
        assertTrue(found.isPresent());
        assertEquals("12345678900", found.get().getDocument());

        // Update
        saved.setName("Carlos Eduardo Silva");
        userSchemaRepository.save(equipment, saved);

        Optional<User> updated = userSchemaRepository.findById(equipment, saved.getId());
        assertTrue(updated.isPresent());
        assertEquals("Carlos Eduardo Silva", updated.get().getName());

        // Delete
        userSchemaRepository.deleteById(equipment, saved.getId());
        assertFalse(userSchemaRepository.existsById(equipment, saved.getId()));
    }

    @Test
    @DisplayName("Exceção 1: Consultar ID inexistente retorna Optional.empty()")
    void testFindByIdNotFound() {
        Optional<User> user = userSchemaRepository.findById(equipment, 999999L);
        assertTrue(user.isEmpty());
    }

    @Test
    @DisplayName("Exceção 2: existsById retorna false para id inexistente")
    void testExistsByIdFalse() {
        assertFalse(userSchemaRepository.existsById(equipment, 999999L));
    }

    @Test
    @DisplayName("Exceção 3: Tentar operar em equipamento cujo schema não existe lança exceção")
    void testOperationOnNonExistentSchema() {
        Equipment nonExistent = new Equipment();
        nonExistent.setId(99999L);
        nonExistent.setBrand(EquipmentBrand.CONTROL_ID);

        assertThrows(Exception.class, () -> userSchemaRepository.findAll(nonExistent));
    }

    @Test
    @DisplayName("Caminho Feliz: findFirstByName retorna o primeiro usuário quando houver duplicidade de nome")
    void testFindFirstByNameTieBreaking() {
        User u1 = new User();
        u1.setName("Maria Santos");
        u1.setDocument("111");
        u1.setApiPayload("{}");
        userSchemaRepository.save(equipment, u1);

        User u2 = new User();
        u2.setName("Maria Santos");
        u2.setDocument("222");
        u2.setApiPayload("{}");
        userSchemaRepository.save(equipment, u2);

        Optional<User> first = userSchemaRepository.findFirstByName(equipment, "maria santos");
        assertTrue(first.isPresent());
        assertEquals(u1.getId(), first.get().getId());
        assertEquals("111", first.get().getDocument());
    }

    @Test
    @DisplayName("Caminho Feliz: searchByNameLike retorna lista filtrada por nome")
    void testSearchByNameLike() {
        User u1 = new User();
        u1.setName("Brian Greene");
        u1.setDocument("101");
        userSchemaRepository.save(equipment, u1);

        User u2 = new User();
        u2.setName("Brian Cox");
        u2.setDocument("102");
        userSchemaRepository.save(equipment, u2);

        User u3 = new User();
        u3.setName("Neil Tyson");
        u3.setDocument("103");
        userSchemaRepository.save(equipment, u3);

        List<User> brians = userSchemaRepository.searchByNameLike(equipment, "brian", 10);
        assertEquals(2, brians.size());
        assertEquals("Brian Greene", brians.get(0).getName());
        assertEquals("Brian Cox", brians.get(1).getName());
    }

    @Test
    @DisplayName("Exceção 4: findFirstByName retorna Optional.empty() para nome inexistente ou nulo")
    void testFindFirstByNameNotFound() {
        assertTrue(userSchemaRepository.findFirstByName(equipment, "Nome Inexistente").isEmpty());
        assertTrue(userSchemaRepository.findFirstByName(equipment, null).isEmpty());
        assertTrue(userSchemaRepository.findFirstByName(equipment, "   ").isEmpty());
    }
}
