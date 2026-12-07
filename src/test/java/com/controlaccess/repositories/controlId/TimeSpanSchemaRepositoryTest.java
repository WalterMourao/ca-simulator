package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.TimeSpan;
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
class TimeSpanSchemaRepositoryTest {

    @Autowired
    private TimeSpanSchemaRepository timeSpanRepository;

    @Autowired
    private TimeZoneSchemaRepository timeZoneRepository;

    @Autowired
    private EquipmentSchemaService schemaService;

    private Equipment equipment;
    private TimeZone timeZone;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(992L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setType(EquipmentType.FACIAL_READER);
        equipment.setName("Catraca Teste TimeSpan");
        equipment.setPort(9992);
        schemaService.createSchemaForEquipment(equipment);

        timeZone = timeZoneRepository.save(equipment, TimeZone.builder().name("Horário Base").build());
    }

    @AfterEach
    void tearDown() {
        schemaService.dropSchemaForEquipment(equipment);
    }

    @Test
    @DisplayName("Happy Path: deve criar, buscar por id e timeZoneId, atualizar e deletar TimeSpan")
    void testHappyPath() {
        TimeSpan span = TimeSpan.builder()
                .timeZoneId(timeZone.getId())
                .start(28800) // 08:00
                .end(64800)   // 18:00
                .sun(0).mon(1).tue(1).wed(1).thu(1).fri(1).sat(0)
                .hol1(0).hol2(0).hol3(0)
                .build();

        TimeSpan saved = timeSpanRepository.save(equipment, span);
        assertThat(saved.getId()).isNotNull();

        Optional<TimeSpan> found = timeSpanRepository.findById(equipment, saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getStart()).isEqualTo(28800);
        assertThat(found.get().getEnd()).isEqualTo(64800);
        assertThat(found.get().getMon()).isEqualTo(1);

        List<TimeSpan> list = timeSpanRepository.findByTimeZoneId(equipment, timeZone.getId());
        assertThat(list).hasSize(1);

        timeSpanRepository.deleteById(equipment, saved.getId());
        assertThat(timeSpanRepository.findById(equipment, saved.getId())).isEmpty();
    }

    @Test
    @DisplayName("Exceção 1: deve falhar quando start > end")
    void testExceptionStartMaiorQueEnd() {
        TimeSpan span = TimeSpan.builder()
                .timeZoneId(timeZone.getId())
                .start(50000)
                .end(40000)
                .build();

        assertThatThrownBy(() -> timeSpanRepository.save(equipment, span))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Horário de início não pode ser maior que o horário de término");
    }

    @Test
    @DisplayName("Exceção 2: deve falhar quando timeZoneId for nulo")
    void testExceptionTimeZoneIdNulo() {
        TimeSpan span = TimeSpan.builder()
                .timeZoneId(null)
                .start(1000)
                .end(2000)
                .build();

        assertThatThrownBy(() -> timeSpanRepository.save(equipment, span))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("time_zone_id é obrigatório");
    }

    @Test
    @DisplayName("Exceção 3: deve falhar quando valores em segundos forem negativos ou maiores que 86400")
    void testExceptionSegundosInvalidos() {
        TimeSpan span = TimeSpan.builder()
                .timeZoneId(timeZone.getId())
                .start(-10)
                .end(90000)
                .build();

        assertThatThrownBy(() -> timeSpanRepository.save(equipment, span))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("entre 0 e 86400");
    }
}
