package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.HikvisionSubscribeDevEventDTO;
import com.controlaccess.dto.hikvision.HikvisionSubscribeDeviceMgmtDTO;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.EquipmentSchemaService;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionDoorService;
import com.controlaccess.services.hikvision.HikvisionEventSubscriptionService;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Base64;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class HikvisionSubscriptionSimulationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private EquipmentSchemaService equipmentSchemaService;

    @Autowired
    private HikvisionDoorService doorService;

    @Autowired
    private HikvisionEventSubscriptionService subscriptionService;

    @MockBean
    private SimulationEngineService simulationEngineService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        List<Equipment> existing = equipmentRepository.findAll();
        for (Equipment e : existing) {
            if (EquipmentBrand.HIKVISION.equals(e.getBrand())) {
                equipment = e;
                break;
            }
        }

        if (equipment == null) {
            equipment = new Equipment();
            equipment.setName("Hikvision Sub Test Device");
            equipment.setBrand(EquipmentBrand.HIKVISION);
            equipment.setPort(9099);
            equipment.setType(EquipmentType.FACIAL_READER);
            equipment.setActive(true);
            equipment = equipmentRepository.save(equipment);
        }

        equipment.setConfiguration("{\"username\":\"admin\",\"password\":\"admin12345\"}");
        equipment = equipmentRepository.save(equipment);

        equipmentSchemaService.createSchemaForEquipment(equipment);
        when(simulationEngineService.isRunning(anyLong())).thenReturn(true);
    }

    private String basicAuthHeader() {
        return "Basic " + Base64.getEncoder().encodeToString("admin:admin12345".getBytes());
    }

    @Test
    @DisplayName("US1 - Happy Path: Criar subscrição com Accept application/json retorna payload JSON direto")
    void testCreateSubscriptionJson() throws Exception {
        HikvisionSubscribeDeviceMgmtDTO request = HikvisionSubscribeDeviceMgmtDTO.builder()
                .subscribeDeviceMgmt(HikvisionSubscribeDeviceMgmtDTO.SubscribeDeviceMgmtData.builder()
                        .eventMode("all")
                        .defenceMode("all")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .header("Accept", "application/json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.SubscribeDeviceMgmtRsp.id", notNullValue()));
    }

    @Test
    @DisplayName("US1 - Happy Path: Criar subscrição com streaming multipart/mixed inicia sessão assíncrona")
    void testCreateSubscriptionMultipartStreaming() throws Exception {
        HikvisionSubscribeDeviceMgmtDTO request = HikvisionSubscribeDeviceMgmtDTO.builder()
                .subscribeDeviceMgmt(HikvisionSubscribeDeviceMgmtDTO.SubscribeDeviceMgmtData.builder()
                        .eventMode("all")
                        .defenceMode("all")
                        .build())
                .build();

        MvcResult result = mockMvc.perform(post("/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .header("Accept", "multipart/mixed")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(request().asyncStarted())
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("multipart/mixed")))
                .andReturn();

        assertNotNull(result);
    }

    @Test
    @DisplayName("US1 & US2 - Happy Path: Heartbeat periódico e broadcast de eventos chegam aos assinantes")
    void testHeartbeatAndEventBroadcast() throws Exception {
        HikvisionSubscribeDeviceMgmtDTO request = HikvisionSubscribeDeviceMgmtDTO.builder()
                .subscribeDeviceMgmt(HikvisionSubscribeDeviceMgmtDTO.SubscribeDeviceMgmtData.builder()
                        .eventMode("all")
                        .defenceMode("all")
                        .build())
                .build();

        MvcResult result = mockMvc.perform(post("/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .header("Accept", "multipart/mixed")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(request().asyncStarted())
                .andReturn();

        // Enviar batimento periódico e eventos de acesso
        assertDoesNotThrow(() -> subscriptionService.sendPeriodicHeartbeats());
        assertDoesNotThrow(() -> subscriptionService.publishAccessEvent(equipment.getId(), "test-uuid", "Door 1", 1, 75, "12345678", "100"));
        assertDoesNotThrow(() -> subscriptionService.publishDevStatusChanged(equipment.getId(), "test-uuid", "Device1", "online"));
    }

    @Test
    @DisplayName("US3 - Happy Path: Consultar status de subscrição existente via queryStatus")
    void testQuerySubscriptionStatus() throws Exception {
        Long subId = doorService.createOrUpdateSubscription(equipment, "all", "all");

        mockMvc.perform(get("/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt/{subId}/queryStatus", equipment.getId(), subId)
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.SubscribeQueryStatusList", hasSize(1)))
                .andExpect(jsonPath("$.SubscribeQueryStatusList[0].Dev.status", is("continue")))
                .andExpect(jsonPath("$.SubscribeQueryStatusList[0].id", is(subId.intValue())))
                .andExpect(jsonPath("$.SubscribeQueryStatusList[0].status", is("success")));
    }

    @Test
    @DisplayName("US4 - Happy Path: Gerenciamento granular de dispositivo em subscrição custom")
    void testGranularDeviceSubscription() throws Exception {
        // Criar subscrição em modo granular
        Long subId = doorService.createOrUpdateSubscription(equipment, "custom", "custom");
        subscriptionService.createStreamingSession(equipment.getId(), subId, "uuid-1", "custom", "custom");

        HikvisionSubscribeDevEventDTO devReq = HikvisionSubscribeDevEventDTO.builder()
                .subscribeDevEvent(HikvisionSubscribeDevEventDTO.SubscribeDevEventData.builder()
                        .devIndex("uuid-1")
                        .uploadMode("all")
                        .build())
                .build();

        // Adicionar dispositivo
        mockMvc.perform(post("/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt/{subId}/devIndex/{uuid}",
                        equipment.getId(), subId, "uuid-1")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(devReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)));

        // Consultar dispositivo
        mockMvc.perform(get("/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt/{subId}/devIndex/{uuid}",
                        equipment.getId(), subId, "uuid-1")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.SubscribeDevEvent.devIndex", is("uuid-1")))
                .andExpect(jsonPath("$.SubscribeDevEvent.uploadMode", is("all")));

        // Remover dispositivo
        mockMvc.perform(delete("/equipment/{id}/ISAPI/Event/notification/unSubscribeDeviceMgmt/{subId}/devIndex/{uuid}",
                        equipment.getId(), subId, "uuid-1")
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)));
    }

    @Test
    @DisplayName("US4 - Exception: Adicionar dispositivo granular quando eventMode é 'all' retorna badParameters")
    void testGranularDeviceRejectedWhenEventModeIsAll() throws Exception {
        Long subId = doorService.createOrUpdateSubscription(equipment, "all", "all");
        subscriptionService.createStreamingSession(equipment.getId(), subId, "uuid-all", "all", "all");

        HikvisionSubscribeDevEventDTO devReq = HikvisionSubscribeDevEventDTO.builder()
                .subscribeDevEvent(HikvisionSubscribeDevEventDTO.SubscribeDevEventData.builder()
                        .devIndex("uuid-all")
                        .uploadMode("all")
                        .build())
                .build();

        mockMvc.perform(post("/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt/{subId}/devIndex/{uuid}",
                        equipment.getId(), subId, "uuid-all")
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(devReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode", is("badParameters")));
    }

    @Test
    @DisplayName("US5 - Happy Path: Cancelar subscrição via DELETE unSubscribeDeviceMgmt encerra stream")
    void testUnsubscribe() throws Exception {
        Long subId = doorService.createOrUpdateSubscription(equipment, "all", "all");
        subscriptionService.createStreamingSession(equipment.getId(), subId, "uuid-1", "all", "all");

        mockMvc.perform(delete("/equipment/{id}/ISAPI/Event/notification/unSubscribeDeviceMgmt/{subId}", equipment.getId(), subId)
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)))
                .andExpect(jsonPath("$.statusString", is("OK")));

        assertFalse(doorService.hasSubscription(equipment, subId));
        assertFalse(subscriptionService.isSessionActive(subId));
    }

    @Test
    @DisplayName("US5 - Exception 1: Consultar status de subscrição inexistente retorna badParameters")
    void testQueryNonExistentSubscription() throws Exception {
        mockMvc.perform(get("/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt/99999/queryStatus", equipment.getId())
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode", is("badParameters")));
    }

    @Test
    @DisplayName("US5 - Exception 2: Cancelar subscrição inexistente retorna badParameters")
    void testUnsubscribeNonExistent() throws Exception {
        mockMvc.perform(delete("/equipment/{id}/ISAPI/Event/notification/unSubscribeDeviceMgmt/99999", equipment.getId())
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode", is("badParameters")));
    }

    @Test
    @DisplayName("US5 - Exception 3: Subscrição com equipamento offline retorna 503")
    void testSubscriptionOfflineEquipment() throws Exception {
        when(simulationEngineService.isRunning(equipment.getId())).thenReturn(false);

        mockMvc.perform(post("/equipment/{id}/ISAPI/Event/notification/subscribeDeviceMgmt", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isServiceUnavailable());
    }
}
