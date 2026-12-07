package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.controlId.ControlIdObjectRecord;
import com.controlaccess.services.EquipmentSchemaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class ControlIdObjectSchemaRepositoryTest {

    @Autowired
    private ControlIdObjectSchemaRepository repository;

    @Autowired
    private EquipmentSchemaService schemaService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(888L);
        equipment.setName("Control iD Objects Test Equip");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.TURNSTILE);
        equipment.setPort(8081);
        equipment.setActive(true);

        schemaService.createSchemaForEquipment(equipment);
        // Limpar tabela
        repository.findAll(equipment).forEach(r -> repository.deleteById(equipment, r.getId()));
    }

    @Test
    @DisplayName("Caminho Feliz: Salvar com ID gerado, buscar por ID, listar por objeto e deletar")
    void testHappyPathCrud() {
        // 1. Salvar objeto users sem ID
        Map<String, Object> userData = Map.of("name", "Roberto Teste", "registration", "9901");
        ControlIdObjectRecord savedUser = repository.save(equipment, "users", userData);

        assertNotNull(savedUser.getId(), "ID gerado da tabela deve existir");
        assertNotNull(savedUser.getObjectId(), "objectId gerado deve existir");
        assertEquals("users", savedUser.getObject());
        assertTrue(savedUser.getContent().contains("Roberto Teste"));
        assertTrue(savedUser.getContent().contains("\"id\":" + savedUser.getObjectId()));

        // 2. Salvar objeto cards com ID pré-definido
        Map<String, Object> cardData = Map.of("id", 555L, "value", 123456, "user_id", savedUser.getObjectId());
        ControlIdObjectRecord savedCard = repository.save(equipment, "cards", cardData);

        assertEquals(555L, savedCard.getObjectId());
        assertEquals("cards", savedCard.getObject());

        // 3. Buscar por ID e Objeto
        Optional<ControlIdObjectRecord> foundCard = repository.findByIdAndObject(equipment, 555L, "cards");
        assertTrue(foundCard.isPresent());
        assertEquals(555L, foundCard.get().getObjectId());

        // 4. Listar por objeto
        List<ControlIdObjectRecord> usersList = repository.findByObject(equipment, "users");
        assertEquals(1, usersList.size());
        assertEquals(savedUser.getObjectId(), usersList.get(0).getObjectId());

        // 5. Atualizar conteúdo
        int updated = repository.updateContent(equipment, savedUser.getObjectId(), "users", Map.of("name", "Roberto Atualizado"));
        assertEquals(1, updated);
        Optional<ControlIdObjectRecord> userAfterUpdate = repository.findById(equipment, savedUser.getId());
        assertTrue(userAfterUpdate.isPresent());
        assertTrue(userAfterUpdate.get().getContent().contains("Roberto Atualizado"));

        // 6. Deletar por ID de linha
        int deleted = repository.deleteById(equipment, savedUser.getId());
        assertEquals(1, deleted);
        assertTrue(repository.findById(equipment, savedUser.getId()).isEmpty());
    }

    @Test
    @DisplayName("Caminho Feliz: Coexistência de objetos de tipos diferentes com exatamente o mesmo ID")
    void testCoexistenceOfDifferentObjectsWithSameId() {
        // Salvar users com id 1
        ControlIdObjectRecord user = repository.save(equipment, "users", Map.of("id", 1L, "name", "User 1"));
        assertEquals(1L, user.getObjectId());

        // Salvar groups também com id 1 (não deve lançar integridade de chave única SYS_PK)
        ControlIdObjectRecord group = repository.save(equipment, "groups", Map.of("id", 1L, "name", "Group 1"));
        assertEquals(1L, group.getObjectId());

        // Salvar access_rules com id 1
        ControlIdObjectRecord rule = repository.save(equipment, "access_rules", Map.of("id", 1L, "name", "Regra 1"));
        assertEquals(1L, rule.getObjectId());

        // Salvar time_zones com id 1
        ControlIdObjectRecord tz = repository.save(equipment, "time_zones", Map.of("id", 1L, "name", "Horario 1"));
        assertEquals(1L, tz.getObjectId());

        // Validar que cada objeto pode ser recuperado individualmente pelo par (object_id, object)
        Optional<ControlIdObjectRecord> foundUser = repository.findByIdAndObject(equipment, 1L, "users");
        Optional<ControlIdObjectRecord> foundGroup = repository.findByIdAndObject(equipment, 1L, "groups");
        Optional<ControlIdObjectRecord> foundRule = repository.findByIdAndObject(equipment, 1L, "access_rules");
        Optional<ControlIdObjectRecord> foundTz = repository.findByIdAndObject(equipment, 1L, "time_zones");

        assertTrue(foundUser.isPresent());
        assertTrue(foundGroup.isPresent());
        assertTrue(foundRule.isPresent());
        assertTrue(foundTz.isPresent());

        // IDs da linha na tabela controlid_objects devem ser distintos
        assertNotEquals(foundUser.get().getId(), foundGroup.get().getId());
        assertNotEquals(foundGroup.get().getId(), foundRule.get().getId());
    }

    @Test
    @DisplayName("Caminho Feliz: Sequência mista de inserções explícitas e automáticas sem colisão")
    void testMixedExplicitAndAutoGeneratedIds() {
        // 1. Inserir objeto users com ID explícito 1
        ControlIdObjectRecord user1 = repository.save(equipment, "users", Map.of("id", 1L, "name", "U1"));
        assertEquals(1L, user1.getObjectId());

        // 2. Inserir próximo objeto users sem ID -> deve gerar sequencialmente 2 (MAX + 1)
        ControlIdObjectRecord user2 = repository.save(equipment, "users", Map.of("name", "U2"));
        assertEquals(2L, user2.getObjectId());

        // 3. Inserir próximo objeto users sem ID -> deve gerar 3
        ControlIdObjectRecord user3 = repository.save(equipment, "users", Map.of("name", "U3"));
        assertEquals(3L, user3.getObjectId());

        // 4. Inserir objeto de outro tipo (groups) sem ID -> deve iniciar sua própria sequência em 1
        ControlIdObjectRecord group1 = repository.save(equipment, "groups", Map.of("name", "G1"));
        assertEquals(1L, group1.getObjectId());

        List<ControlIdObjectRecord> allUsers = repository.findByObject(equipment, "users");
        assertEquals(3, allUsers.size());
    }

    @Test
    @DisplayName("Caminho Feliz: Inserção com mesmo ID no mesmo tipo de objeto realiza atualização (upsert) sem duplicar")
    void testDuplicateIdSameObjectTypePerformsUpsertWithoutConstraintViolation() {
        // 1. Inserir users com ID 1
        ControlIdObjectRecord user1 = repository.save(equipment, "users", Map.of("id", 1L, "name", "Usuário Inicial"));
        assertEquals(1L, user1.getObjectId());

        // 2. Inserir novamente users com o mesmo ID 1 e dados alterados
        ControlIdObjectRecord user1Updated = repository.save(equipment, "users", Map.of("id", 1L, "name", "Usuário Sobrescrito"));
        assertEquals(1L, user1Updated.getObjectId());

        // 3. Validar que não houve duplicação de registro para o mesmo tipo
        List<ControlIdObjectRecord> usersList = repository.findByObject(equipment, "users");
        assertEquals(1, usersList.size(), "Deve existir apenas 1 registro para o tipo users");
        assertTrue(usersList.get(0).getContent().contains("Usuário Sobrescrito"));
    }

    @Test
    @DisplayName("Exceção 1: Salvar objeto com equipamento nulo ou sem id deve lançar exceção")
    void testSaveWithNullEquipment() {
        assertThrows(RuntimeException.class, () -> repository.save(null, "users", Map.of("name", "Teste")));

        Equipment noId = new Equipment();
        noId.setBrand(EquipmentBrand.CONTROL_ID);
        assertThrows(RuntimeException.class, () -> repository.save(noId, "users", Map.of("name", "Teste")));
    }

    @Test
    @DisplayName("Exceção 2: Salvar objeto com nome do objeto nulo ou vazio deve lançar exceção")
    void testSaveWithNullOrEmptyObjectType() {
        assertThrows(RuntimeException.class, () -> repository.save(equipment, null, Map.of("name", "Teste")));
        assertThrows(RuntimeException.class, () -> repository.save(equipment, "   ", Map.of("name", "Teste")));
    }

    @Test
    @DisplayName("Exceção 3: Deletar ID inexistente deve retornar 0 alterações sem lançar exceção")
    void testDeleteNonExistentId() {
        int changes = repository.deleteById(equipment, 9999999L);
        assertEquals(0, changes);

        int filterChanges = repository.deleteByObjectAndFilter(equipment, "cards", Map.of("cards", Map.of("id", 8888888L)));
        assertEquals(0, filterChanges);
    }
}
