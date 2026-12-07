package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.hikvision.HikvisionCard;
import com.controlaccess.models.hikvision.HikvisionPerson;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionCardRepository;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
public class HikvisionCardSimulationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private HikvisionPersonRepository personRepository;

    @Autowired
    private HikvisionCardRepository cardRepository;

    @MockBean
    private SimulationEngineService simulationEngineService;

    private Equipment testEquipment;
    private HikvisionPerson testPerson;

    @BeforeEach
    void setUp() {
        cardRepository.deleteAll();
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
            testEquipment.setName("Catraca Hikvision Test");
            testEquipment.setBrand(EquipmentBrand.HIKVISION);
            testEquipment.setPort(9096);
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
                .name("Carlos Alberto")
                .userType("normal")
                .equipment(testEquipment)
                .build();
        testPerson = personRepository.save(testPerson);

        when(simulationEngineService.isRunning(anyLong())).thenReturn(true);
    }

    private String basicAuthHeader() {
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:admin12345".getBytes());
    }


    // --- User Story 1: Record Card (Happy path & Exceptions) ---

    @Test
    @DisplayName("US1 Happy Path: Deve cadastrar e vincular cartão à pessoa com sucesso")
    void testRecordCardSuccess() throws Exception {
        HikvisionCardInfoDTO request = HikvisionCardInfoDTO.builder()
                .cardInfo(HikvisionCardInfoDTO.CardInfoItem.builder()
                        .employeeNo("1001")
                        .cardNo("CARD-999")
                        .cardType("normalCard")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + testEquipment.getId() + "/ISAPI/AccessControl/CardInfo/Record")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(1))
                .andExpect(jsonPath("$.statusString").value("OK"))
                .andExpect(jsonPath("$.subStatusCode").value("ok"));
    }

    @Test
    @DisplayName("US1 Exception 1: Deve rejeitar cartão vinculado a pessoa inexistente")
    void testRecordCardPersonNotFound() throws Exception {
        HikvisionCardInfoDTO request = HikvisionCardInfoDTO.builder()
                .cardInfo(HikvisionCardInfoDTO.CardInfoItem.builder()
                        .employeeNo("99999") // non-existent
                        .cardNo("CARD-999")
                        .cardType("normalCard")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + testEquipment.getId() + "/ISAPI/AccessControl/CardInfo/Record")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode").value("employeeNoNotExist"));
    }

    @Test
    @DisplayName("US1 Exception 2: Deve rejeitar cartão duplicado no mesmo equipamento")
    void testRecordCardDuplicate() throws Exception {
        HikvisionCard existing = HikvisionCard.builder()
                .cardNo("CARD-DUPLICATE")
                .cardType("normalCard")
                .person(testPerson)
                .equipment(testEquipment)
                .build();
        cardRepository.save(existing);

        HikvisionCardInfoDTO request = HikvisionCardInfoDTO.builder()
                .cardInfo(HikvisionCardInfoDTO.CardInfoItem.builder()
                        .employeeNo("1001")
                        .cardNo("CARD-DUPLICATE")
                        .cardType("normalCard")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + testEquipment.getId() + "/ISAPI/AccessControl/CardInfo/Record")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode").value("cardNoAlreadyExist"));
    }

    // --- User Story 2: Count & Search Cards ---

    @Test
    @DisplayName("US2 Happy Path: Deve retornar contagem de cartões")
    void testCountCards() throws Exception {
        HikvisionCard c1 = HikvisionCard.builder()
                .cardNo("CARD-001")
                .cardType("normalCard")
                .person(testPerson)
                .equipment(testEquipment)
                .build();
        HikvisionCard c2 = HikvisionCard.builder()
                .cardNo("CARD-002")
                .cardType("patrolCard")
                .person(testPerson)
                .equipment(testEquipment)
                .build();
        cardRepository.saveAll(List.of(c1, c2));

        mockMvc.perform(get("/equipment/" + testEquipment.getId() + "/ISAPI/AccessControl/CardInfo/Count")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CardInfoCount.cardNumber").value(2));
    }

    @Test
    @DisplayName("US2 Happy Path: Deve pesquisar cartões com suporte a paginação e filtros")
    void testSearchCards() throws Exception {
        HikvisionCard c1 = HikvisionCard.builder()
                .cardNo("CARD-001")
                .cardType("normalCard")
                .person(testPerson)
                .equipment(testEquipment)
                .build();
        cardRepository.save(c1);

        HikvisionCardInfoSearchCondDTO searchCond = HikvisionCardInfoSearchCondDTO.builder()
                .cardInfoSearchCond(HikvisionCardInfoSearchCondDTO.CardInfoSearchCondItem.builder()
                        .searchID("search-1")
                        .searchResultPosition(0)
                        .maxResults(10)
                        .build())
                .build();

        mockMvc.perform(post("/equipment/" + testEquipment.getId() + "/ISAPI/AccessControl/CardInfo/Search")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(searchCond)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CardInfoSearch.responseStatusStrg").value("OK"))
                .andExpect(jsonPath("$.CardInfoSearch.totalMatches").value(1))
                .andExpect(jsonPath("$.CardInfoSearch.CardInfo[0].cardNo").value("CARD-001"));
    }

    // --- User Story 3: Modify & Delete Cards ---

    @Test
    @DisplayName("US3 Happy Path: Deve modificar cardType do cartão com sucesso")
    void testModifyCard() throws Exception {
        HikvisionCard c1 = HikvisionCard.builder()
                .cardNo("CARD-MOD")
                .cardType("normalCard")
                .person(testPerson)
                .equipment(testEquipment)
                .build();
        cardRepository.save(c1);

        HikvisionCardInfoDTO modifyReq = HikvisionCardInfoDTO.builder()
                .cardInfo(HikvisionCardInfoDTO.CardInfoItem.builder()
                        .employeeNo("1001")
                        .cardNo("CARD-MOD")
                        .cardType("patrolCard")
                        .build())
                .build();

        mockMvc.perform(put("/equipment/" + testEquipment.getId() + "/ISAPI/AccessControl/CardInfo/Modify")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(modifyReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(1));

        HikvisionCard updated = cardRepository.findByEquipmentIdAndCardNo(testEquipment.getId(), "CARD-MOD").orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("patrolCard", updated.getCardType());
    }

    @Test
    @DisplayName("US3 Happy Path: Deve excluir cartões por CardNoList")
    void testDeleteCardsByCardNoList() throws Exception {
        HikvisionCard c1 = HikvisionCard.builder()
                .cardNo("CARD-DEL-1")
                .cardType("normalCard")
                .person(testPerson)
                .equipment(testEquipment)
                .build();
        cardRepository.save(c1);

        HikvisionCardInfoDelCondDTO delReq = HikvisionCardInfoDelCondDTO.builder()
                .cardInfoDelCond(HikvisionCardInfoDelCondDTO.CardInfoDelCondItem.builder()
                        .cardNoList(List.of(new HikvisionCardInfoDelCondDTO.CardNoItem("CARD-DEL-1")))
                        .build())
                .build();

        mockMvc.perform(put("/equipment/" + testEquipment.getId() + "/ISAPI/AccessControl/CardInfo/Delete")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(delReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(1));

        org.junit.jupiter.api.Assertions.assertFalse(cardRepository.existsByEquipmentIdAndCardNo(testEquipment.getId(), "CARD-DEL-1"));
    }

    @Test
    @DisplayName("US3 Exception 3: Deve rejeitar exclusão com CardNoList e EmployeeNoList simultaneamente")
    void testDeleteCardsMutuallyExclusive() throws Exception {
        HikvisionCardInfoDelCondDTO delReq = HikvisionCardInfoDelCondDTO.builder()
                .cardInfoDelCond(HikvisionCardInfoDelCondDTO.CardInfoDelCondItem.builder()
                        .cardNoList(List.of(new HikvisionCardInfoDelCondDTO.CardNoItem("CARD-DEL-1")))
                        .employeeNoList(List.of(new HikvisionCardInfoDelCondDTO.EmployeeNoItem("1001")))
                        .build())
                .build();

        mockMvc.perform(put("/equipment/" + testEquipment.getId() + "/ISAPI/AccessControl/CardInfo/Delete")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(delReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode").value("badParameters"));
    }
}
