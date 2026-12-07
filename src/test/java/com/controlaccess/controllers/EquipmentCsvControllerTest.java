package com.controlaccess.controllers;

import com.controlaccess.dto.EquipmentImportSummary;
import com.controlaccess.models.Equipment;
import com.controlaccess.services.EquipmentCsvService;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.EquipmentStateService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EquipmentController.class)
class EquipmentCsvControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private EquipmentStateService equipmentStateService;

    @MockBean
    private EquipmentCsvService equipmentCsvService;

    @MockBean
    private com.controlaccess.repositories.controlId.UserSchemaRepository userSchemaRepository;

    @MockBean
    private com.controlaccess.services.controlId.ControlIdAuthorizationEventService authorizationEventService;

    @Test
    @DisplayName("US1 - Deve retornar arquivo CSV com content-type e header apropriados")
    void shouldExportEquipmentsCsv() throws Exception {
        doAnswer(invocation -> {
            OutputStream os = invocation.getArgument(0);
            os.write("name,port,type,brand\n".getBytes(StandardCharsets.UTF_8));
            return null;
        }).when(equipmentCsvService).exportEquipmentsToCsv(any(OutputStream.class));

        mockMvc.perform(get("/equipment/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"equipments.csv\""))
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(content().string("name,port,type,brand\n"));

        verify(equipmentCsvService, times(1)).exportEquipmentsToCsv(any(OutputStream.class));
    }

    @Test
    @DisplayName("US2 - Deve renderizar fragmento modal de importação")
    void shouldRenderImportModalFragment() throws Exception {
        mockMvc.perform(get("/equipment/import-modal"))
                .andExpect(status().isOk())
                .andExpect(view().name("fragments/equipment_import_modal"));
    }

    @Test
    @DisplayName("US2 - Deve processar importação com sucesso e redirecionar com flash attributes")
    void shouldImportEquipmentsFileSuccessfully() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "equipments.csv",
                "text/csv",
                "name,port,type,brand\nCatraca,8001,TURNSTILE,CONTROL_ID\n".getBytes(StandardCharsets.UTF_8)
        );

        EquipmentImportSummary summary = EquipmentImportSummary.builder()
                .totalProcessed(1)
                .successCount(1)
                .errorCount(0)
                .errors(Collections.emptyList())
                .build();

        when(equipmentCsvService.importEquipmentsFromCsv(any(InputStream.class))).thenReturn(summary);

        mockMvc.perform(multipart("/equipment/import").file(file))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipment"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(equipmentCsvService, times(1)).importEquipmentsFromCsv(any(InputStream.class));
    }

    @Test
    @DisplayName("US2 - Deve tratar envio de arquivo vazio com mensagem de erro")
    void shouldHandleEmptyFileInImportEndpoint() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "empty.csv",
                "text/csv",
                new byte[0]
        );

        mockMvc.perform(multipart("/equipment/import").file(file))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipment"))
                .andExpect(flash().attributeExists("errorMessage"));

        verify(equipmentCsvService, never()).importEquipmentsFromCsv(any(InputStream.class));
    }
}
