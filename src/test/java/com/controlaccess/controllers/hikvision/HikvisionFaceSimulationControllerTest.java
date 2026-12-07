package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.hikvision.HikvisionFace;
import com.controlaccess.models.hikvision.HikvisionPerson;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionFaceRepository;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
public class HikvisionFaceSimulationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private HikvisionPersonRepository personRepository;

    @Autowired
    private HikvisionFaceRepository faceRepository;

    @MockBean
    private SimulationEngineService simulationEngineService;

    private Equipment testEquipment;
    private HikvisionPerson testPerson;

    @BeforeEach
    void setUp() {
        faceRepository.deleteAll();
        personRepository.deleteAll();

        List<Equipment> existing = equipmentRepository.findAll();
        for (Equipment e : existing) {
            if (EquipmentBrand.HIKVISION.equals(e.getBrand())) {
                testEquipment = e;
                break;
            }
        }

        if (testEquipment == null) {
            testEquipment = new Equipment();
            testEquipment.setName("Face Terminal Hikvision Test");
            testEquipment.setBrand(EquipmentBrand.HIKVISION);
            testEquipment.setPort(9097);
            testEquipment.setType(com.controlaccess.models.EquipmentType.FACIAL_READER);
            testEquipment.setActive(true);
            testEquipment = equipmentRepository.save(testEquipment);
        }

        if (testEquipment.getConfiguration() == null || testEquipment.getConfiguration().isEmpty()) {
            testEquipment.setConfiguration("{\"username\":\"admin\",\"password\":\"admin12345\"}");
            testEquipment = equipmentRepository.save(testEquipment);
        }

        testPerson = HikvisionPerson.builder()
                .employeeNo("1001")
                .document("1001")
                .name("Mariana Souza")
                .userType("normal")
                .equipment(testEquipment)
                .build();
        testPerson = personRepository.save(testPerson);

        when(simulationEngineService.isRunning(anyLong())).thenReturn(true);
    }

    private String basicAuthHeader() {
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:admin12345".getBytes());
    }

    @Test
    @DisplayName("POST FaceDataRecord via Multipart: Happy Path")
    void testRecordFaceMultipartSuccess() throws Exception {
        HikvisionFaceInfoDTO infoDTO = HikvisionFaceInfoDTO.builder()
                .faceInfo(HikvisionFaceInfoDTO.FaceInfoItem.builder()
                        .employeeNo("1001")
                        .faceLibType("blackFD")
                        .build())
                .build();
        String jsonPayload = objectMapper.writeValueAsString(infoDTO);

        MockMultipartFile faceDataPart = new MockMultipartFile(
                "FaceDataRecord", "", "application/json", jsonPayload.getBytes());
        MockMultipartFile imagePart = new MockMultipartFile(
                "FaceImage", "face.jpg", "image/jpeg", "TEST_IMAGE_CONTENT".getBytes());

        mockMvc.perform(multipart("/equipment/" + testEquipment.getId() + "/ISAPI/Intelligent/FDLib/FaceDataRecord")
                        .file(faceDataPart)
                        .file(imagePart)
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(1))
                .andExpect(jsonPath("$.statusString").value("OK"));

        assertEquals(1, faceRepository.countByEquipmentId(testEquipment.getId()));
    }

    @Test
    @DisplayName("PUT FDSetUp via Multipart: Happy Path")
    void testSetUpFaceMultipartSuccess() throws Exception {
        HikvisionFPIDDTO fpidDTO = HikvisionFPIDDTO.builder()
                .fpid("1001")
                .faceLibType("blackFD")
                .build();
        String jsonPayload = objectMapper.writeValueAsString(fpidDTO);

        MockMultipartFile fpidPart = new MockMultipartFile(
                "FPID", "", "application/json", jsonPayload.getBytes());
        MockMultipartFile imagePart = new MockMultipartFile(
                "FaceImage", "face2.jpg", "image/jpeg", "NEW_IMAGE_BYTES".getBytes());

        mockMvc.perform(multipart("/equipment/" + testEquipment.getId() + "/ISAPI/Intelligent/FDLib/FDSetUp")
                        .file(fpidPart)
                        .file(imagePart)
                        .header("Authorization", basicAuthHeader())
                        .with(request -> { request.setMethod("PUT"); return request; }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(1));

        assertEquals(1, faceRepository.countByEquipmentId(testEquipment.getId()));
    }

    @Test
    @DisplayName("POST FaceDataRecord: Exception - Person Not Found")
    void testRecordFacePersonNotFound() throws Exception {
        HikvisionFaceInfoDTO infoDTO = HikvisionFaceInfoDTO.builder()
                .faceInfo(HikvisionFaceInfoDTO.FaceInfoItem.builder()
                        .employeeNo("999999")
                        .faceLibType("blackFD")
                        .build())
                .build();
        String jsonPayload = objectMapper.writeValueAsString(infoDTO);

        MockMultipartFile faceDataPart = new MockMultipartFile(
                "FaceDataRecord", "", "application/json", jsonPayload.getBytes());
        MockMultipartFile imagePart = new MockMultipartFile(
                "FaceImage", "face.jpg", "image/jpeg", "IMG".getBytes());

        mockMvc.perform(multipart("/equipment/" + testEquipment.getId() + "/ISAPI/Intelligent/FDLib/FaceDataRecord")
                        .file(faceDataPart)
                        .file(imagePart)
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statusCode").value(4))
                .andExpect(jsonPath("$.subStatusCode").value("employeeNoNotExist"));
    }

    @Test
    @DisplayName("GET Count: Happy Path")
    void testCountFacesSuccess() throws Exception {
        HikvisionFace face = HikvisionFace.builder()
                .equipment(testEquipment)
                .person(testPerson)
                .faceLibType("blackFD")
                .imageBytes("IMAGE_BYTES".getBytes())
                .faceUrl("/equipment/" + testEquipment.getId() + "/HikGatewayStorage/pic?faceId=1")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        faceRepository.save(face);

        mockMvc.perform(get("/equipment/" + testEquipment.getId() + "/ISAPI/Intelligent/FDLib/Count")
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.FaceInfoCount.faceNumber").value(1));
    }

    @Test
    @DisplayName("POST FDSearch: Search by FPID and general search")
    void testSearchFaces() throws Exception {
        HikvisionFace face = HikvisionFace.builder()
                .equipment(testEquipment)
                .person(testPerson)
                .faceLibType("blackFD")
                .imageBytes("IMAGE_BYTES".getBytes())
                .faceUrl("/equipment/" + testEquipment.getId() + "/HikGatewayStorage/pic?faceId=1")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        faceRepository.save(face);

        HikvisionFaceInfoSearchCondDTO searchDto = HikvisionFaceInfoSearchCondDTO.builder()
                .faceInfoSearchCond(HikvisionFaceInfoSearchCondDTO.FaceInfoSearchCondItem.builder()
                        .searchResultPosition(0)
                        .maxResults(10)
                        .fpid("1001")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + testEquipment.getId() + "/ISAPI/Intelligent/FDLib/FDSearch")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(searchDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.FaceInfoSearch.responseStatusStrg").value("OK"))
                .andExpect(jsonPath("$.FaceInfoSearch.totalMatches").value(1))
                .andExpect(jsonPath("$.FaceInfoSearch.MatchList[0].FPID").value("1001"));
    }

    @Test
    @DisplayName("GET Picture Storage: Download Face Image")
    void testGetFaceImageSuccess() throws Exception {
        HikvisionFace face = HikvisionFace.builder()
                .equipment(testEquipment)
                .person(testPerson)
                .faceLibType("blackFD")
                .imageBytes("MY_JPEG_DATA".getBytes())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        face = faceRepository.save(face);

        mockMvc.perform(get("/equipment/" + testEquipment.getId() + "/HikGatewayStorage/pic")
                        .header("Authorization", basicAuthHeader())
                        .param("faceId", String.valueOf(face.getId())))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes("MY_JPEG_DATA".getBytes()));
    }

    @Test
    @DisplayName("PUT FDSearch/Delete: Delete Face by EmployeeNoList")
    void testDeleteFaceSuccess() throws Exception {
        HikvisionFace face = HikvisionFace.builder()
                .equipment(testEquipment)
                .person(testPerson)
                .faceLibType("blackFD")
                .imageBytes("BYTES".getBytes())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        faceRepository.save(face);

        HikvisionFaceInfoDelCondDTO delDto = HikvisionFaceInfoDelCondDTO.builder()
                .faceInfoDelCond(HikvisionFaceInfoDelCondDTO.FaceInfoDelCondItem.builder()
                        .employeeNoList(Collections.singletonList(
                                new HikvisionFaceInfoDelCondDTO.EmployeeNoItem("1001")))
                        .build())
                .build();

        mockMvc.perform(put("/equipment/" + testEquipment.getId() + "/ISAPI/Intelligent/FDLib/FDSearch/Delete")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(delDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(1));

        assertEquals(0, faceRepository.countByEquipmentId(testEquipment.getId()));
    }

    @Test
    @DisplayName("Simulation Stopped: Returns 503")
    void testSimulationStopped() throws Exception {
        when(simulationEngineService.isRunning(testEquipment.getId())).thenReturn(false);

        mockMvc.perform(get("/equipment/" + testEquipment.getId() + "/ISAPI/Intelligent/FDLib/Count")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isServiceUnavailable());
    }
}
