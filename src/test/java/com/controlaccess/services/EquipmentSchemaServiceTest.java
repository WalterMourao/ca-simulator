package com.controlaccess.services;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.services.impl.EquipmentSchemaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class EquipmentSchemaServiceTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private EquipmentSchemaService schemaService;

    @BeforeEach
    void setUp() {
        schemaService = new EquipmentSchemaServiceImpl(jdbcTemplate);
    }

    @Test
    @DisplayName("Deve criar schema e tabela users com sucesso para equipamento")
    void testCreateSchemaSuccess() {
        Equipment eq = new Equipment();
        eq.setId(991L);
        eq.setBrand(EquipmentBrand.CONTROL_ID);
        eq.setType(EquipmentType.FACIAL_READER);
        eq.setName("Facial Sala 1");
        eq.setPort(9091);

        schemaService.createSchemaForEquipment(eq);

        assertTrue(schemaService.schemaExists(eq), "Schema deveria existir após criação");

        String schemaRaw = com.controlaccess.util.EquipmentSchemaHelper.getSchemaName(eq);
        Integer usersTableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'users'",
                Integer.class, schemaRaw);
        Integer groupsTableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'groups'",
                Integer.class, schemaRaw);
        Integer userGroupsTableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'user_groups'",
                Integer.class, schemaRaw);

        assertEquals(1, usersTableCount);
        assertEquals(1, groupsTableCount);
        assertEquals(1, userGroupsTableCount);

        // Cleanup
        schemaService.dropSchemaForEquipment(eq);
        assertFalse(schemaService.schemaExists(eq), "Schema não deveria mais existir após drop");
    }

    @Test
    @DisplayName("Exceção 1: Lança IllegalArgumentException se equipamento for nulo")
    void testCreateSchemaWithNullEquipment() {
        assertThrows(IllegalArgumentException.class, () -> schemaService.createSchemaForEquipment(null));
    }

    @Test
    @DisplayName("Exceção 2: Lança IllegalArgumentException se id ou brand for nulo ao dropar schema")
    void testDropSchemaWithIncompleteEquipment() {
        Equipment eq = new Equipment();
        eq.setId(null);
        eq.setBrand(EquipmentBrand.CONTROL_ID);

        assertThrows(IllegalArgumentException.class, () -> schemaService.dropSchemaForEquipment(eq));
    }

    @Test
    @DisplayName("Exceção 3: schemaExists retorna false para equipamento com dados nulos")
    void testSchemaExistsWithNull() {
        assertFalse(schemaService.schemaExists(null));
        Equipment eq = new Equipment();
        assertFalse(schemaService.schemaExists(eq));
    }
}
