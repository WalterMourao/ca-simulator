package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.HikvisionEventNotificationAlertDTO;
import com.controlaccess.dto.hikvision.HikvisionHttpHostNotificationListDTO;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.hikvision.HikvisionAlarmListeningServer;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.EquipmentSchemaService;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionAlarmListeningService;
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

import java.util.Base64;
import java.util.Collections;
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
public class HikvisionAlarmListeningSimulationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private EquipmentSchemaService equipmentSchemaService;

    @Autowired
    private HikvisionAlarmListeningService alarmListeningService;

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
            equipment.setName("Hikvision Alarm Listening Test Device");
            equipment.setBrand(EquipmentBrand.HIKVISION);
            equipment.setPort(9098);
            equipment.setType(EquipmentType.FACIAL_READER);
            equipment.setActive(true);
            equipment = equipmentRepository.save(equipment);
        }

        equipment.setConfiguration("{\"username\":\"admin\",\"password\":\"admin12345\"}");
        equipment = equipmentRepository.save(equipment);

        equipmentSchemaService.createSchemaForEquipment(equipment);
        when(simulationEngineService.isRunning(anyLong())).thenReturn(true);
        alarmListeningService.deleteAllListeningServers(equipment);
    }

    private String basicAuthHeader() {
        return "Basic " + Base64.getEncoder().encodeToString("admin:admin12345".getBytes());
    }

    private HikvisionHttpHostNotificationListDTO createSampleListDTO(String id, int port, String mode, String minorEvent) {
        HikvisionHttpHostNotificationListDTO.HttpHostNotificationData data =
                HikvisionHttpHostNotificationListDTO.HttpHostNotificationData.builder()
                        .id(id)
                        .url("/ISAPI/Event/notification/uploadEvent?format=json")
                        .protocolType("HTTP")
                        .addressingFormatType("ipaddress")
                        .ipAddress("127.0.0.1")
                        .portNo(port)
                        .enable(true)
                        .subscribeEvent(HikvisionHttpHostNotificationListDTO.SubscribeEventData.builder()
                                .heartbeat(30)
                                .eventMode(mode)
                                .minorEvent(minorEvent)
                                .build())
                        .build();

        return HikvisionHttpHostNotificationListDTO.builder()
                .httpHostNotificationList(Collections.singletonList(
                        HikvisionHttpHostNotificationListDTO.HttpHostNotificationItem.builder()
                                .httpHostNotification(data)
                                .build()))
                .build();
    }

    @Test
    @DisplayName("US1 - Happy Path: Cadastrar (POST) e Consultar (GET) servidores de escuta via rota de equipamento")
    void testAddAndGetAlarmListeningHosts() throws Exception {
        HikvisionHttpHostNotificationListDTO payload = createSampleListDTO("1", 8081, "all", null);

        // 1. POST
        mockMvc.perform(post("/equipment/{id}/ISAPI/Event/notification/httpHosts", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)))
                .andExpect(jsonPath("$.statusString", is("OK")));

        // 2. GET
        mockMvc.perform(get("/equipment/{id}/ISAPI/Event/notification/httpHosts", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.HttpHostNotificationList", hasSize(1)))
                .andExpect(jsonPath("$.HttpHostNotificationList[0].HttpHostNotification.id", is("1")))
                .andExpect(jsonPath("$.HttpHostNotificationList[0].HttpHostNotification.portNo", is(8081)))
                .andExpect(jsonPath("$.HttpHostNotificationList[0].HttpHostNotification.ipAddress", is("127.0.0.1")))
                .andExpect(jsonPath("$.HttpHostNotificationList[0].HttpHostNotification.SubscribeEvent.eventMode", is("all")));
    }

    @Test
    @DisplayName("US1 - Happy Path: Cadastrar e Consultar via rota direta /ISAPI com query param devIndex")
    void testAddAndGetDirectIsapiWithDevIndex() throws Exception {
        HikvisionHttpHostNotificationListDTO payload = createSampleListDTO("2", 8082, "all", null);

        mockMvc.perform(post("/ISAPI/Event/notification/httpHosts")
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json")
                        .param("devIndex", String.valueOf(equipment.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)));

        mockMvc.perform(get("/ISAPI/Event/notification/httpHosts")
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json")
                        .param("devIndex", String.valueOf(equipment.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.HttpHostNotificationList", hasSize(1)))
                .andExpect(jsonPath("$.HttpHostNotificationList[0].HttpHostNotification.id", is("2")))
                .andExpect(jsonPath("$.HttpHostNotificationList[0].HttpHostNotification.portNo", is(8082)));
    }

    @Test
    @DisplayName("US1 - Happy Path: Atualizar (PUT) servidores de escuta substituindo configuração anterior")
    void testUpdateAlarmListeningHostsPut() throws Exception {
        // Cadastra servidor inicial
        HikvisionHttpHostNotificationListDTO initial = createSampleListDTO("1", 8081, "all", null);
        alarmListeningService.addOrUpdateListeningServers(equipment, initial);

        // Atualiza via PUT com novo servidor ID 3
        HikvisionHttpHostNotificationListDTO updated = createSampleListDTO("3", 9090, "list", "1,75");

        mockMvc.perform(put("/equipment/{id}/ISAPI/Event/notification/httpHosts", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updated)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)));

        // Valida que o servidor 1 foi substituído pelo 3
        mockMvc.perform(get("/equipment/{id}/ISAPI/Event/notification/httpHosts", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.HttpHostNotificationList", hasSize(1)))
                .andExpect(jsonPath("$.HttpHostNotificationList[0].HttpHostNotification.id", is("3")))
                .andExpect(jsonPath("$.HttpHostNotificationList[0].HttpHostNotification.portNo", is(9090)))
                .andExpect(jsonPath("$.HttpHostNotificationList[0].HttpHostNotification.SubscribeEvent.eventMode", is("list")))
                .andExpect(jsonPath("$.HttpHostNotificationList[0].HttpHostNotification.SubscribeEvent.minorEvent", is("1,75")));
    }

    @Test
    @DisplayName("US4 - Happy Path: Excluir (DELETE) todos os servidores de escuta")
    void testDeleteAlarmListeningHosts() throws Exception {
        HikvisionHttpHostNotificationListDTO payload = createSampleListDTO("1", 8081, "all", null);
        alarmListeningService.addOrUpdateListeningServers(equipment, payload);
        assertEquals(1, alarmListeningService.getListeningServers(equipment).size());

        // DELETE
        mockMvc.perform(delete("/equipment/{id}/ISAPI/Event/notification/httpHosts", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)));

        // GET confirma lista vazia
        mockMvc.perform(get("/equipment/{id}/ISAPI/Event/notification/httpHosts", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.HttpHostNotificationList", hasSize(0)));
    }

    @Test
    @DisplayName("US2 - Happy Path: Despacho de eventos de acesso respeitando modo 'all' e filtro 'list'")
    void testDispatchAccessEventPush() {
        // Cadastra servidor com modo 'list' para eventos 75
        HikvisionHttpHostNotificationListDTO payload = createSampleListDTO("1", 59999, "list", "1,75");
        alarmListeningService.addOrUpdateListeningServers(equipment, payload);

        // Evento elegível (subEventType = 75)
        HikvisionEventNotificationAlertDTO eligibleAlert = HikvisionEventNotificationAlertDTO.builder()
                .eventNotificationAlert(HikvisionEventNotificationAlertDTO.EventNotificationAlertData.builder()
                        .eventType("AccessControllerEvent")
                        .accessControllerEvent(HikvisionEventNotificationAlertDTO.AccessControllerEventData.builder()
                                .majorEventType(1)
                                .subEventType(75)
                                .build())
                        .build())
                .build();

        assertDoesNotThrow(() -> alarmListeningService.dispatchAccessEvent(equipment, eligibleAlert));

        // Evento inelegível (subEventType = 999)
        HikvisionEventNotificationAlertDTO ineligibleAlert = HikvisionEventNotificationAlertDTO.builder()
                .eventNotificationAlert(HikvisionEventNotificationAlertDTO.EventNotificationAlertData.builder()
                        .eventType("AccessControllerEvent")
                        .accessControllerEvent(HikvisionEventNotificationAlertDTO.AccessControllerEventData.builder()
                                .majorEventType(1)
                                .subEventType(999)
                                .build())
                        .build())
                .build();

        assertDoesNotThrow(() -> alarmListeningService.dispatchAccessEvent(equipment, ineligibleAlert));
    }

    @Test
    @DisplayName("US3 - Happy Path: Transmissão periódica de batimentos cardíacos (Heartbeat)")
    void testHeartbeatDispatch() {
        HikvisionAlarmListeningServer server = HikvisionAlarmListeningServer.builder()
                .id("1")
                .equipmentId(equipment.getId())
                .url("/api/heartbeat")
                .protocolType("HTTP")
                .addressingFormatType("ipaddress")
                .ipAddress("127.0.0.1")
                .portNo(59998)
                .heartbeat(1)
                .enable(true)
                .build();

        assertDoesNotThrow(() -> alarmListeningService.sendHeartbeatToServer(equipment, server));
        assertNotNull(server.getLastHeartbeatSent());
        assertDoesNotThrow(() -> alarmListeningService.sendPeriodicHeartbeats());
    }

    // ==========================================
    // CENÁRIOS DE EXCEÇÃO (CONSTITUIÇÃO III)
    // ==========================================

    @Test
    @DisplayName("Exceção 1: Validação de parâmetros inválidos (porta fora de 1-65535 ou URL vazia) retorna 400 Bad Request")
    void testInvalidParameters() throws Exception {
        // Porta inválida 99999
        HikvisionHttpHostNotificationListDTO invalidPortPayload = createSampleListDTO("1", 99999, "all", null);

        mockMvc.perform(post("/equipment/{id}/ISAPI/Event/notification/httpHosts", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidPortPayload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statusCode", is(4)))
                .andExpect(jsonPath("$.subStatusCode", is("badParameters")))
                .andExpect(jsonPath("$.errorMsg", containsString("Porta")));

        // URL vazia
        HikvisionHttpHostNotificationListDTO emptyUrlPayload = createSampleListDTO("1", 8080, "all", null);
        emptyUrlPayload.getHttpHostNotificationList().get(0).getHttpHostNotification().setUrl("   ");

        mockMvc.perform(post("/equipment/{id}/ISAPI/Event/notification/httpHosts", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyUrlPayload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode", is("badParameters")))
                .andExpect(jsonPath("$.errorMsg", containsString("URL")));
    }

    @Test
    @DisplayName("Exceção 2: Equipamento inexistente (404) ou desligado (503)")
    void testNonExistentOrNotRunningEquipment() throws Exception {
        // Equipamento inexistente
        mockMvc.perform(get("/equipment/{id}/ISAPI/Event/notification/httpHosts", 999999L)
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json"))
                .andExpect(status().isNotFound());

        // Equipamento com simulação parada
        when(simulationEngineService.isRunning(equipment.getId())).thenReturn(false);

        mockMvc.perform(get("/equipment/{id}/ISAPI/Event/notification/httpHosts", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json"))
                .andExpect(status().isServiceUnavailable());

        // devIndex ausente em chamada direta
        when(simulationEngineService.isRunning(anyLong())).thenReturn(true);
        mockMvc.perform(get("/ISAPI/Event/notification/httpHosts")
                        .header("Authorization", basicAuthHeader())
                        .param("format", "json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode", is("badParameters")));
    }

    @Test
    @DisplayName("Exceção 3: Resiliência contra destinos externos inalcançáveis sem travar a simulação")
    void testUnreachableHostResilience() {
        HikvisionAlarmListeningServer unreachableServer = HikvisionAlarmListeningServer.builder()
                .id("99")
                .equipmentId(equipment.getId())
                .url("/unreachable")
                .protocolType("HTTP")
                .addressingFormatType("ipaddress")
                .ipAddress("192.0.2.1") // Endereço de documentação não roteável (TEST-NET-1)
                .portNo(59997)
                .enable(true)
                .build();

        // O envio assíncrono para host não roteável não deve propagar exceção para o chamador
        assertDoesNotThrow(() -> {
            alarmListeningService.sendPushNotificationAsync(unreachableServer, "test-payload").join();
        });
    }
}
