package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.repositories.EquipmentRepository;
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

import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class HikvisionPersonSimulationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @MockBean
    private SimulationEngineService simulationEngineService;

    @Autowired
    private HikvisionPersonRepository personRepository;

    private Equipment hikEquipment;

    @BeforeEach
    void setUp() {
        personRepository.deleteAll();

        List<Equipment> existing = equipmentRepository.findAll();
        for (Equipment e : existing) {
            if (EquipmentBrand.HIKVISION.equals(e.getBrand())) {
                hikEquipment = e;
                break;
            }
        }

        if (hikEquipment == null) {
            hikEquipment = new Equipment();
            hikEquipment.setName("Hikvision Turnstile");
            hikEquipment.setType(EquipmentType.TURNSTILE);
            hikEquipment.setBrand(EquipmentBrand.HIKVISION);
            hikEquipment.setPort(9095);
            hikEquipment.setConfiguration("{\"username\":\"admin\",\"password\":\"admin12345\"}");
            hikEquipment = equipmentRepository.save(hikEquipment);
        }

        when(simulationEngineService.isRunning(hikEquipment.getId())).thenReturn(true);
    }

    private String basicAuthHeader() {
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:admin12345".getBytes());
    }

    @Test
    @DisplayName("GET capabilities - Returns 200 with AccessControlCap")
    void testGetCapabilities() throws Exception {
        mockMvc.perform(get("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/capabilities?format=json")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.AccessControlCap.maxPeopleRecordNum", is(6000)))
                .andExpect(jsonPath("$.AccessControlCap.maxCardRecordNum", is(10000)))
                .andExpect(jsonPath("$.AccessControlCap.maxFaceRecordNum", is(6000)));
    }

    @Test
    @DisplayName("POST UserInfo/Record - Add single person successfully")
    void testRecordSinglePerson() throws Exception {
        HikvisionUserInfoListDTO request = HikvisionUserInfoListDTO.builder()
                .userInfo(List.of(
                        HikvisionUserInfoDTO.builder()
                                .employeeNo("1001")
                                .name("Carlos Alberto")
                                .userType("normal")
                                .doorRight("1")
                                .valid(HikvisionUserInfoDTO.ValidPeriod.builder()
                                        .enable(true)
                                        .beginTime("2026-01-01T00:00:00")
                                        .endTime("2037-12-31T23:59:59")
                                        .timeType("local")
                                        .build())
                                .build()
                ))
                .build();

        mockMvc.perform(post("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/UserInfo/Record?format=json")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.UserInfoOutList.UserInfoOut[0].employeeNo", is("1001")))
                .andExpect(jsonPath("$.UserInfoOutList.UserInfoOut[0].statusCode", is(1)))
                .andExpect(jsonPath("$.UserInfoOutList.UserInfoOut[0].statusString", is("OK")));
    }

    @Test
    @DisplayName("PUT UserInfo/Modify - Update person details successfully")
    void testModifyPerson() throws Exception {
        // First record person
        HikvisionUserInfoListDTO recordReq = HikvisionUserInfoListDTO.builder()
                .userInfo(List.of(
                        HikvisionUserInfoDTO.builder()
                                .employeeNo("1002")
                                .name("Original Name")
                                .userType("normal")
                                .build()
                ))
                .build();

        mockMvc.perform(post("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/UserInfo/Record?format=json")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recordReq)))
                .andExpect(status().isOk());

        // Now modify
        HikvisionEditUserInfoDTO editReq = HikvisionEditUserInfoDTO.builder()
                .userInfo(HikvisionUserInfoDTO.builder()
                        .employeeNo("1002")
                        .name("Updated Name")
                        .userType("visitor")
                        .build())
                .build();

        mockMvc.perform(put("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/UserInfo/Modify?format=json")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(editReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)))
                .andExpect(jsonPath("$.statusString", is("OK")));
    }

    @Test
    @DisplayName("GET UserInfo/Count - Returns total persons count")
    void testCountPersons() throws Exception {
        mockMvc.perform(get("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/UserInfo/Count?format=json")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.UserInfoCount.userNumber", notNullValue()));
    }

    @Test
    @DisplayName("POST UserInfo/Search - Returns paginated person results")
    void testSearchPersons() throws Exception {
        HikvisionUserInfoSearchCondDTO searchReq = HikvisionUserInfoSearchCondDTO.builder()
                .userInfoSearchCond(HikvisionUserInfoSearchCondDTO.UserInfoSearchCond.builder()
                        .searchID("search_123")
                        .searchResultPosition(0)
                        .maxResults(10)
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/UserInfo/Search?format=json")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(searchReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.UserInfoSearch.searchID", is("search_123")))
                .andExpect(jsonPath("$.UserInfoSearch.responseStatusStrg", is("OK")))
                .andExpect(jsonPath("$.UserInfoSearch.numOfMatches", notNullValue()));
    }

    @Test
    @DisplayName("PUT UserInfoDetail/Delete and GET DeleteProcess - Delete by employeeNo")
    void testDeleteAndProcess() throws Exception {
        HikvisionUserInfoDetailDTO delReq = HikvisionUserInfoDetailDTO.builder()
                .userInfoDetail(HikvisionUserInfoDetailDTO.UserInfoDetail.builder()
                        .mode("byEmployeeNo")
                        .employeeNoList(List.of(HikvisionUserInfoDetailDTO.EmployeeNoItem.builder().employeeNo("1001").build()))
                        .build())
                .build();

        mockMvc.perform(put("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/UserInfoDetail/Delete?format=json")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(delReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)));

        mockMvc.perform(get("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/UserInfoDetail/DeleteProcess?format=json")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.UserInfoDetailDeleteProcess.status", is("success")));
    }

    // ==========================================
    // Exception / Quality Tests (Constitution Principle III)
    // ==========================================

    @Test
    @DisplayName("Exception 1: Unauthenticated request receives 401 challenge")
    void testUnauthenticatedChallenge() throws Exception {
        mockMvc.perform(get("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/capabilities?format=json"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"))
                .andExpect(jsonPath("$.subStatusCode", is("badAuthorization")));
    }

    @Test
    @DisplayName("Exception 2: Batch size exceeding 30 persons returns badParameters")
    void testBatchSizeExceeds30ReturnsError() throws Exception {
        List<HikvisionUserInfoDTO> list = new ArrayList<>();
        for (int i = 1; i <= 31; i++) {
            list.add(HikvisionUserInfoDTO.builder().employeeNo("emp_" + i).name("Name " + i).build());
        }
        HikvisionUserInfoListDTO batchRequest = HikvisionUserInfoListDTO.builder().userInfo(list).build();

        mockMvc.perform(post("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/UserInfo/Record?format=json")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(batchRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode", is("badParameters")));
    }

    @Test
    @DisplayName("Exception 3: Request to stopped equipment returns 503")
    void testStoppedEquipmentReturns503() throws Exception {
        when(simulationEngineService.isRunning(hikEquipment.getId())).thenReturn(false);

        mockMvc.perform(get("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/capabilities?format=json")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    @DisplayName("Exception 4: Missing employeeNo in modify returns badParameters")
    void testMissingEmployeeNoInModify() throws Exception {
        HikvisionEditUserInfoDTO editReq = HikvisionEditUserInfoDTO.builder()
                .userInfo(HikvisionUserInfoDTO.builder().name("No Id Person").build())
                .build();

        mockMvc.perform(put("/equipment/" + hikEquipment.getId() + "/ISAPI/AccessControl/UserInfo/Modify?format=json")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(editReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode", is("badParameters")));
    }
}
