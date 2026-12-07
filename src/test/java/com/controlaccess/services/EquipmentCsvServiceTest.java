package com.controlaccess.services;

import com.controlaccess.dto.EquipmentImportSummary;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.impl.EquipmentCsvServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EquipmentCsvServiceTest {

    @Mock
    private EquipmentRepository equipmentRepository;

    @Mock
    private EquipmentService equipmentService;

    @InjectMocks
    private EquipmentCsvServiceImpl equipmentCsvService;

    private Equipment eq1;
    private Equipment eq2;

    @BeforeEach
    void setUp() {
        eq1 = new Equipment();
        eq1.setId(1L);
        eq1.setName("Catraca Principal");
        eq1.setPort(8081);
        eq1.setType(EquipmentType.TURNSTILE);
        eq1.setBrand(EquipmentBrand.CONTROL_ID);
        eq1.setActive(true);

        eq2 = new Equipment();
        eq2.setId(2L);
        eq2.setName("Leitor Facial Recepcao");
        eq2.setPort(8082);
        eq2.setType(EquipmentType.FACIAL_READER);
        eq2.setBrand(EquipmentBrand.HIKVISION);
        eq2.setActive(true);
    }

    @Test
    @DisplayName("US1 - Deve exportar equipamentos ativos para CSV com cabeçalho correto")
    void shouldExportEquipmentsToCsvSuccessfully() {
        when(equipmentService.findAllActive()).thenReturn(Arrays.asList(eq1, eq2));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        equipmentCsvService.exportEquipmentsToCsv(out);

        String csv = out.toString(StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("name,port,type,brand\n") || csv.startsWith("name,port,type,brand\r\n"));
        assertTrue(csv.contains("Catraca Principal,8081,TURNSTILE,CONTROL_ID"));
        assertTrue(csv.contains("Leitor Facial Recepcao,8082,FACIAL_READER,HIKVISION"));
    }

    @Test
    @DisplayName("US1 - Deve exportar apenas cabeçalho quando não houver equipamentos ativos")
    void shouldExportOnlyHeaderWhenNoActiveEquipments() {
        when(equipmentService.findAllActive()).thenReturn(Collections.emptyList());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        equipmentCsvService.exportEquipmentsToCsv(out);

        String csv = out.toString(StandardCharsets.UTF_8).trim();
        assertEquals("name,port,type,brand", csv);
    }

    @Test
    @DisplayName("US2 - Happy Path: Deve importar equipamentos válidos a partir do CSV")
    void shouldImportValidEquipmentsSuccessfully() {
        String csvContent = "name,port,type,brand\n" +
                "Catraca Entrada,8090,TURNSTILE,CONTROL_ID\n" +
                "Torniquete Fabrica,8091,TURNSTILE,HIKVISION\n";

        ByteArrayInputStream in = new ByteArrayInputStream(csvContent.getBytes(StandardCharsets.UTF_8));
        when(equipmentRepository.findByPort(anyInt())).thenReturn(Optional.empty());

        EquipmentImportSummary summary = equipmentCsvService.importEquipmentsFromCsv(in);

        assertEquals(2, summary.getTotalProcessed());
        assertEquals(2, summary.getSuccessCount());
        assertEquals(0, summary.getErrorCount());
        assertTrue(summary.getErrors().isEmpty());
        verify(equipmentService, times(2)).saveEquipment(any(Equipment.class));
    }

    @Test
    @DisplayName("US2 - Exceção 1: Deve rejeitar arquivo vazio ou sem linhas de dados")
    void shouldHandleEmptyFileException() {
        String csvContent = "";
        ByteArrayInputStream in = new ByteArrayInputStream(csvContent.getBytes(StandardCharsets.UTF_8));

        EquipmentImportSummary summary = equipmentCsvService.importEquipmentsFromCsv(in);

        assertEquals(0, summary.getSuccessCount());
        assertTrue(summary.getErrorCount() > 0);
        assertTrue(summary.getErrors().get(0).toLowerCase().contains("vazio"));
        verify(equipmentService, never()).saveEquipment(any(Equipment.class));
    }

    @Test
    @DisplayName("US2 - Exceção 2: Deve reportar erro para porta já existente na base de dados")
    void shouldHandleDuplicatePortWithDatabaseException() {
        String csvContent = "name,port,type,brand\n" +
                "Catraca Duplicada,8081,TURNSTILE,CONTROL_ID\n";

        ByteArrayInputStream in = new ByteArrayInputStream(csvContent.getBytes(StandardCharsets.UTF_8));
        when(equipmentRepository.findByPort(8081)).thenReturn(Optional.of(eq1));

        EquipmentImportSummary summary = equipmentCsvService.importEquipmentsFromCsv(in);

        assertEquals(0, summary.getSuccessCount());
        assertEquals(1, summary.getErrorCount());
        assertTrue(summary.getErrors().get(0).contains("8081"));
        verify(equipmentService, never()).saveEquipment(any(Equipment.class));
    }

    @Test
    @DisplayName("US2 - Exceção 3: Deve reportar erro para enums inválidos e portas fora da faixa")
    void shouldHandleInvalidEnumsAndPortRangeExceptions() {
        String csvContent = "name,port,type,brand\n" +
                "Catraca Invalida,900,UNKNOWN_TYPE,INVALID_BRAND\n";

        ByteArrayInputStream in = new ByteArrayInputStream(csvContent.getBytes(StandardCharsets.UTF_8));

        EquipmentImportSummary summary = equipmentCsvService.importEquipmentsFromCsv(in);

        assertEquals(0, summary.getSuccessCount());
        assertEquals(1, summary.getErrorCount());
        assertFalse(summary.getErrors().isEmpty());
        verify(equipmentService, never()).saveEquipment(any(Equipment.class));
    }
}
