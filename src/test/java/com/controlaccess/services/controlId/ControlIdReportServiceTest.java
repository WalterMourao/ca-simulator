package com.controlaccess.services.controlId;

import com.controlaccess.dto.controlid.ControlIdReportRequestDTO;
import com.controlaccess.dto.controlid.ControlIdReportRequestDTO.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.controlId.ControlIdObjectSchemaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ControlIdReportServiceTest {

    @Mock
    private ControlIdObjectSchemaRepository objectSchemaRepository;

    private ControlIdReportService reportService;
    private Equipment equipment;

    @BeforeEach
    void setUp() {
        reportService = new ControlIdReportService(objectSchemaRepository);
        equipment = new Equipment();
        equipment.setId(1L);
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
    }

    @Test
    @DisplayName("Deve gerar relatório formatado com colunas, contador, alinhamento e largura fixa")
    void testGenerateReportWithCustomColumns() {
        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("users"), any()))
                .thenReturn(List.of(
                        Map.of("id", 1, "name", "Walter"),
                        Map.of("id", 2, "name", "Jesse")
                ));

        ControlIdReportRequestDTO request = ControlIdReportRequestDTO.builder()
                .object("users")
                .header("NOME;ID;SEQ;STATUS")
                .delimiter(";")
                .line_break("\n")
                .columns(List.of(
                        ReportColumnDTO.builder()
                                .type("object_field")
                                .field("name")
                                .format(ReportColumnFormatDTO.builder()
                                        .adjustment(1) // esquerda
                                        .width(10)
                                        .fill(" ")
                                        .format("%s")
                                        .build())
                                .build(),
                        ReportColumnDTO.builder()
                                .type("object_field")
                                .field("id")
                                .format(ReportColumnFormatDTO.builder()
                                        .adjustment(2) // direita
                                        .width(5)
                                        .fill("0")
                                        .format("%d")
                                        .build())
                                .build(),
                        ReportColumnDTO.builder()
                                .type("counter")
                                .counter(ReportCounterDTO.builder().offset(10).step(5).build())
                                .format(ReportColumnFormatDTO.builder()
                                        .adjustment(2)
                                        .width(4)
                                        .fill("0")
                                        .format("%d")
                                        .build())
                                .build(),
                        ReportColumnDTO.builder()
                                .type("fixed")
                                .fixed("ATIVO")
                                .build()
                ))
                .build();

        String report = reportService.generateReport(equipment, request);
        assertNotNull(report);

        String[] lines = report.split("\n");
        assertEquals(3, lines.length);
        assertEquals("NOME;ID;SEQ;STATUS", lines[0]);
        // Walter alinhado à esquerda em 10 posições, ID 00001, contador 0010, ATIVO
        assertEquals("Walter    ;00001;0010;ATIVO", lines[1]);
        assertEquals("Jesse     ;00002;0015;ATIVO", lines[2]);
    }

    @Test
    @DisplayName("Deve ordenar registros com base no parâmetro order")
    void testGenerateReportWithOrdering() {
        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("users"), any()))
                .thenReturn(List.of(
                        Map.of("id", 2, "name", "Walter"),
                        Map.of("id", 1, "name", "Jesse")
                ));

        ControlIdReportRequestDTO request = ControlIdReportRequestDTO.builder()
                .object("users")
                .order(List.of("ascending", "name"))
                .line_break("\n")
                .columns(List.of(
                        ReportColumnDTO.builder().type("object_field").field("name").build()
                ))
                .build();

        String report = reportService.generateReport(equipment, request);
        String[] lines = report.split("\n");
        assertEquals("Jesse", lines[0]);
        assertEquals("Walter", lines[1]);
    }

    @Test
    @DisplayName("Deve lançar exceção se object for nulo ou vazio")
    void testGenerateReportMissingObject() {
        ControlIdReportRequestDTO request = ControlIdReportRequestDTO.builder().object("").build();
        assertThrows(IllegalArgumentException.class, () -> reportService.generateReport(equipment, request));
    }
}
