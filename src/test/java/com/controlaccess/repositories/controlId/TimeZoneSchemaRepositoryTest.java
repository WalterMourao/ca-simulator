package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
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
class TimeZoneSchemaRepositoryTest {

    @Autowired
    private TimeZoneSchemaRepository timeZoneRepository;

    @Autowired
    private EquipmentSchemaService schemaService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(991L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.FACIAL_READER);
        equipment.setName("Catraca Teste TimeZone");
        equipment.setPort(9991);
        schemaService.createSchemaForEquipment(equipment);
    }

    @AfterEach
    void tearDown() {
        schemaService.dropSchemaForEquipment(equipment);
    }

    @Test
    @DisplayName("Happy Path: deve criar, buscar por id, listar e excluir TimeZone")
    void testHappyPath() {
        TimeZone tz = TimeZone.builder()
                .name("Horário Comercial 08-18")
                .build();

        TimeZone saved = timeZoneRepository.save(equipment, tz);
        assertThat(saved.getId()).isNotNull();

        Optional<TimeZone> found = timeZoneRepository.findById(equipment, saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Horário Comercial 08-18");

        List<TimeZone> list = timeZoneRepository.findAll(equipment);
        assertThat(list).isNotEmpty();

        timeZoneRepository.deleteById(equipment, saved.getId());
        assertThat(timeZoneRepository.findById(equipment, saved.getId())).isEmpty();
    }

    @Test
    @DisplayName("Exceção 1: deve falhar ao salvar TimeZone com equipamento nulo")
    void testExceptionEquipamentoNulo() {
        TimeZone tz = TimeZone.builder().name("Teste").build();
        assertThatThrownBy(() -> timeZoneRepository.save(null, tz))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("Exceção 2: deve falhar ao salvar TimeZone com nome vazio ou nulo")
    void testExceptionNomeObrigatorio() {
        TimeZone tz = TimeZone.builder().name("").build();
        assertThatThrownBy(() -> timeZoneRepository.save(equipment, tz))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Nome do horário é obrigatório");
    }

    @Test
    @DisplayName("Exceção 3: deve falhar ao buscar por id com parâmetro id nulo")
    void testExceptionIdNulo() {
        assertThatThrownBy(() -> timeZoneRepository.findById(equipment, null))
                .isInstanceOf(RuntimeException.class);
    }
}
