package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.hikvision.HikvisionPerson;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionFingerprintRepository;
import com.controlaccess.repositories.hikvision.HikvisionPersonRepository;
import com.controlaccess.services.SimulationEngineService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class HikvisionFingerprintSimulationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private HikvisionPersonRepository personRepository;

    @Autowired
    private HikvisionFingerprintRepository fingerprintRepository;

    @MockBean
    private SimulationEngineService simulationEngineService;

    private Equipment equipment;
    private HikvisionPerson person;

    @BeforeEach
    void setUp() {
        fingerprintRepository.deleteAll();
        personRepository.deleteAll();

        List<Equipment> existing = equipmentRepository.findAll();
        for (Equipment e : existing) {
            if (EquipmentBrand.HIKVISION.equals(e.getBrand())) {
                equipment = e;
                break;
            }
        }

        if (equipment == null) {
            equipment = new Equipment();
            equipment.setName("Hikvision Fingerprint Test Device");
            equipment.setBrand(EquipmentBrand.HIKVISION);
            equipment.setPort(9097);
            equipment.setType(EquipmentType.FACIAL_READER);
            equipment.setActive(true);
            equipment = equipmentRepository.save(equipment);
        }

        if (equipment.getConfiguration() == null || equipment.getConfiguration().isEmpty()) {
            equipment.setConfiguration("{\"username\":\"admin\",\"password\":\"admin12345\"}");
            equipment = equipmentRepository.save(equipment);
        }

        person = HikvisionPerson.builder()
                .equipment(equipment)
                .employeeNo("101")
                .document("101")
                .name("Test User")
                .userType("normal")
                .build();
        person = personRepository.save(person);

        when(simulationEngineService.isRunning(anyLong())).thenReturn(true);
    }

    private String basicAuthHeader() {
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:admin12345".getBytes());
    }

    // --- Happy Path Tests ---

    @Test
    @DisplayName("US1 - FingerPrintDownload successfully enrolls a fingerprint")
    void testDownloadFingerprintSuccess() throws Exception {
        HikvisionFingerPrintCfgDTO cfg = HikvisionFingerPrintCfgDTO.builder()
                .fingerPrintCfg(HikvisionFingerPrintCfgDTO.FingerPrintCfgData.builder()
                        .employeeNo("101")
                        .fingerPrintID(1)
                        .fingerType("normalFP")
                        .fingerData("MzAxJCvpJFiId03BFFiIb0LZJTiID1VtJEis5VDRJUiEg1RlFhiUh2rVFTiA==")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrintDownload")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cfg)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)))
                .andExpect(jsonPath("$.statusString", is("OK")))
                .andExpect(jsonPath("$.subStatusCode", is("ok")));

        // Check progress
        mockMvc.perform(get("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrintProgress")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.FingerPrintStatus.totalStatus", is(1)))
                .andExpect(jsonPath("$.FingerPrintStatus.StatusList[0].cardReaderRecvStatus", is(1)));
    }

    @Test
    @DisplayName("US2 - FingerPrintUpload and CaptureFingerPrint succeed")
    void testUploadAndCaptureFingerprint() throws Exception {
        // First enroll finger 1
        HikvisionFingerPrintCfgDTO cfg = HikvisionFingerPrintCfgDTO.builder()
                .fingerPrintCfg(HikvisionFingerPrintCfgDTO.FingerPrintCfgData.builder()
                        .employeeNo("101")
                        .fingerPrintID(1)
                        .fingerType("normalFP")
                        .fingerData("MzAxJCvpJFiId03BFFiIb0LZJTiID1VtJEis5VDRJUiEg1RlFhiUh2rVFTiA==")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrintDownload")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cfg)))
                .andExpect(status().isOk());

        // Upload/search
        HikvisionFingerPrintCondDTO cond = HikvisionFingerPrintCondDTO.builder()
                .fingerPrintCond(HikvisionFingerPrintCondDTO.FingerPrintCondData.builder()
                        .searchID("search-1")
                        .employeeNo("101")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrintUpload")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cond)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.FingerPrintInfo.status", is("OK")))
                .andExpect(jsonPath("$.FingerPrintInfo.FingerPrintList", hasSize(1)))
                .andExpect(jsonPath("$.FingerPrintInfo.FingerPrintList[0].fingerPrintID", is(1)));

        // Capture fingerprint
        HikvisionCaptureFingerPrintCondDTO capCond = HikvisionCaptureFingerPrintCondDTO.builder()
                .captureFingerPrintCond(HikvisionCaptureFingerPrintCondDTO.CaptureFingerPrintCondData.builder()
                        .fingerNo(2)
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/CaptureFingerPrint")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(capCond)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CaptureFingerPrint.fingerNo", is(2)))
                .andExpect(jsonPath("$.CaptureFingerPrint.fingerPrintQuality", notNullValue()))
                .andExpect(jsonPath("$.CaptureFingerPrint.fingerData", notNullValue()));

        // Capabilities
        mockMvc.perform(get("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/CaptureFingerPrint/capabilities")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CaptureFingerPrint.CaptureFingerPrintCond.fingerNo.max", is(10)));
    }

    @Test
    @DisplayName("US3 - FingerPrintModify and Delete work correctly")
    void testModifyAndDeleteFingerprint() throws Exception {
        // Enroll finger 1
        HikvisionFingerPrintCfgDTO cfg = HikvisionFingerPrintCfgDTO.builder()
                .fingerPrintCfg(HikvisionFingerPrintCfgDTO.FingerPrintCfgData.builder()
                        .employeeNo("101")
                        .fingerPrintID(1)
                        .fingerType("normalFP")
                        .fingerData("MzAxJCvpJFiId03BFFiIb0LZJTiID1VtJEis5VDRJUiEg1RlFhiUh2rVFTiA==")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrintDownload")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cfg)))
                .andExpect(status().isOk());

        // Modify to hijackFP
        HikvisionFingerPrintModifyDTO mod = HikvisionFingerPrintModifyDTO.builder()
                .fingerPrintModify(HikvisionFingerPrintModifyDTO.FingerPrintModifyData.builder()
                        .employeeNo("101")
                        .fingerPrintID(1)
                        .fingerType("hijackFP")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrintModify")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mod)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)));

        // Delete finger 1
        HikvisionFingerPrintDeleteDTO del = HikvisionFingerPrintDeleteDTO.builder()
                .fingerPrintDelete(HikvisionFingerPrintDeleteDTO.FingerPrintDeleteData.builder()
                        .mode("byEmployeeNo")
                        .employeeNoDetail(HikvisionFingerPrintDeleteDTO.EmployeeNoDetailData.builder()
                                .employeeNo("101")
                                .fingerPrintID(List.of(1))
                                .build())
                        .build())
                .build();

        mockMvc.perform(put("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrint/Delete")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(del)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)));

        // Delete process status
        mockMvc.perform(get("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrint/DeleteProcess")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.FingerPrintDeleteProcess.status", is("success")));

        // Verify upload now returns NoFP
        HikvisionFingerPrintCondDTO cond = HikvisionFingerPrintCondDTO.builder()
                .fingerPrintCond(HikvisionFingerPrintCondDTO.FingerPrintCondData.builder()
                        .searchID("search-2")
                        .employeeNo("101")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrintUpload")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cond)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.FingerPrintInfo.status", is("NoFP")));
    }

    // --- Exception & Negative Flow Tests ---

    @Test
    @DisplayName("Exception 1 - Enroll for non-existent employee returns employeeNoNotExist")
    void testDownloadFingerprintEmployeeNotExist() throws Exception {
        HikvisionFingerPrintCfgDTO cfg = HikvisionFingerPrintCfgDTO.builder()
                .fingerPrintCfg(HikvisionFingerPrintCfgDTO.FingerPrintCfgData.builder()
                        .employeeNo("999999")
                        .fingerPrintID(1)
                        .fingerData("MzAxJCvpJFiId03BFFiIb0LZJTiID1VtJEis5VDRJUiEg1RlFhiUh2rVFTiA==")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrintDownload")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cfg)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(4)))
                .andExpect(jsonPath("$.subStatusCode", is("employeeNoNotExist")));
    }

    @Test
    @DisplayName("Exception 2 - Invalid fingerPrintID (< 1 or > 10) returns badParameters")
    void testDownloadFingerprintInvalidFingerID() throws Exception {
        HikvisionFingerPrintCfgDTO cfg = HikvisionFingerPrintCfgDTO.builder()
                .fingerPrintCfg(HikvisionFingerPrintCfgDTO.FingerPrintCfgData.builder()
                        .employeeNo("101")
                        .fingerPrintID(15)
                        .fingerData("MzAxJCvpJFiId03BFFiIb0LZJTiID1VtJEis5VDRJUiEg1RlFhiUh2rVFTiA==")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrintDownload")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cfg)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(4)))
                .andExpect(jsonPath("$.subStatusCode", is("badParameters")));
    }

    @Test
    @DisplayName("Exception 3 - Call API when simulation is stopped returns 503")
    void testSimulationStoppedReturns503() throws Exception {
        when(simulationEngineService.isRunning(anyLong())).thenReturn(false);

        mockMvc.perform(get("/equipment/" + equipment.getId() + "/ISAPI/AccessControl/FingerPrintProgress")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isServiceUnavailable());
    }
}
