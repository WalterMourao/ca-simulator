package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.AccessRule;
import com.controlaccess.models.controlId.AccessRuleTimeZone;
import com.controlaccess.models.controlId.TimeZone;
import com.controlaccess.services.EquipmentSchemaService;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class AccessRuleTimeZoneSchemaRepositoryTest {

    @Autowired
    private AccessRuleTimeZoneSchemaRepository repository;

    @Autowired
    private AccessRuleSchemaRepository accessRuleRepository;

    @Autowired
    private TimeZoneSchemaRepository timeZoneRepository;

    @Autowired
    private EquipmentSchemaService schemaService;

    private Equipment equipment;
    private AccessRule rule;
    private TimeZone timeZone;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(993L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.FACIAL_READER);
        equipment.setName("Catraca Teste Artz");
        equipment.setPort(9993);
        schemaService.createSchemaForEquipment(equipment);

        rule = accessRuleRepository.save(equipment, AccessRule.builder().name("Regra Teste").type(0).priority(1).build());
        timeZone = timeZoneRepository.save(equipment, TimeZone.builder().name("Horário Teste").build());
    }

    @AfterEach
    void tearDown() {
        schemaService.dropSchemaForEquipment(equipment);
    }

    @Test
    @DisplayName("Happy Path: deve criar, buscar por id/ruleId/tzId e deletar vínculo regra-horário")
    void testHappyPath() {
        AccessRuleTimeZone artz = AccessRuleTimeZone.builder()
                .accessRuleId(rule.getId())
                .timeZoneId(timeZone.getId())
                .build();

        AccessRuleTimeZone saved = repository.save(equipment, artz);
        assertThat(saved.getId()).isNotNull();

        Optional<AccessRuleTimeZone> found = repository.findById(equipment, saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getAccessRuleId()).isEqualTo(rule.getId());
        assertThat(found.get().getTimeZoneId()).isEqualTo(timeZone.getId());

        List<AccessRuleTimeZone> byRule = repository.findByAccessRuleId(equipment, rule.getId());
        assertThat(byRule).hasSize(1);

        List<AccessRuleTimeZone> byTz = repository.findByTimeZoneId(equipment, timeZone.getId());
        assertThat(byTz).hasSize(1);

        repository.deleteById(equipment, saved.getId());
        assertThat(repository.findById(equipment, saved.getId())).isEmpty();
    }

    @Test
    @DisplayName("Exceção 1: deve falhar ao tentar salvar vínculo duplicado")
    void testExceptionDuplicado() {
        AccessRuleTimeZone artz1 = AccessRuleTimeZone.builder()
                .accessRuleId(rule.getId())
                .timeZoneId(timeZone.getId())
                .build();
        repository.save(equipment, artz1);

        AccessRuleTimeZone artz2 = AccessRuleTimeZone.builder()
                .accessRuleId(rule.getId())
                .timeZoneId(timeZone.getId())
                .build();

        assertThatThrownBy(() -> repository.save(equipment, artz2))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("já existe");
    }

    @Test
    @DisplayName("Exceção 2: deve falhar quando access_rule_id ou time_zone_id for nulo")
    void testExceptionCamposNulos() {
        AccessRuleTimeZone artz = AccessRuleTimeZone.builder()
                .accessRuleId(null)
                .timeZoneId(timeZone.getId())
                .build();

        assertThatThrownBy(() -> repository.save(equipment, artz))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("são obrigatórios");
    }

    @Test
    @DisplayName("Exceção 3: deve falhar quando equipamento for nulo")
    void testExceptionEquipamentoNulo() {
        AccessRuleTimeZone artz = AccessRuleTimeZone.builder()
                .accessRuleId(rule.getId())
                .timeZoneId(timeZone.getId())
                .build();

        assertThatThrownBy(() -> repository.save(null, artz))
                .isInstanceOf(RuntimeException.class);
    }
}
