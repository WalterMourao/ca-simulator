package com.controlaccess.controllers.hikvision;

import com.controlaccess.dto.hikvision.HikvisionRemoteControlDoorDTO;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.hikvision.HikvisionDoorState;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.EquipmentSchemaService;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionDoorService;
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
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class HikvisionDoorSimulationControllerTest {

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
            equipment.setName("Hikvision Door Test Device");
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
    }

    private String basicAuthHeader() {
        return "Basic " + Base64.getEncoder().encodeToString("admin:admin12345".getBytes());
    }

    @Test
    @DisplayName("US1 - Happy Path: PUT RemoteControl/door/1 com alwaysOpen deve persistir status 2 (remain open)")
    void testRemoteControlAlwaysOpen() throws Exception {
        HikvisionRemoteControlDoorDTO request = HikvisionRemoteControlDoorDTO.builder()
                .remoteControlDoor(HikvisionRemoteControlDoorDTO.RemoteControlDoorData.builder()
                        .cmd("alwaysOpen")
                        .build())
                .build();

        mockMvc.perform(put("/equipment/{id}/ISAPI/AccessControl/RemoteControl/door/1", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)))
                .andExpect(jsonPath("$.statusString", is("OK")))
                .andExpect(jsonPath("$.subStatusCode", is("ok")));

        // Verifica na memória
        HikvisionDoorState state = doorService.getDoorState(equipment, 1).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(2, state.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("alwaysOpen", state.getLastCommand());
    }

    @Test
    @DisplayName("US1 - Happy Path: PUT RemoteControl/door/1 com alwaysClose deve persistir status 3 (remain closed)")
    void testRemoteControlAlwaysClose() throws Exception {
        HikvisionRemoteControlDoorDTO request = HikvisionRemoteControlDoorDTO.builder()
                .remoteControlDoor(HikvisionRemoteControlDoorDTO.RemoteControlDoorData.builder()
                        .cmd("alwaysClose")
                        .build())
                .build();

        mockMvc.perform(put("/equipment/{id}/ISAPI/AccessControl/RemoteControl/door/1", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)));

        HikvisionDoorState state = doorService.getDoorState(equipment, 1).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(3, state.getStatus());
    }

    @Test
    @DisplayName("US1 - Happy Path: PUT RemoteControl/door/1 com open (pulso) e close (normal)")
    void testRemoteControlOpenAndClose() throws Exception {
        HikvisionRemoteControlDoorDTO openReq = HikvisionRemoteControlDoorDTO.builder()
                .remoteControlDoor(HikvisionRemoteControlDoorDTO.RemoteControlDoorData.builder()
                        .cmd("open")
                        .build())
                .build();

        mockMvc.perform(put("/equipment/{id}/ISAPI/AccessControl/RemoteControl/door/1", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(openReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)));

        HikvisionDoorState stateOpen = doorService.getDoorState(equipment, 1).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(4, stateOpen.getStatus()); // open or closed

        HikvisionRemoteControlDoorDTO closeReq = HikvisionRemoteControlDoorDTO.builder()
                .remoteControlDoor(HikvisionRemoteControlDoorDTO.RemoteControlDoorData.builder()
                        .cmd("close")
                        .build())
                .build();

        mockMvc.perform(put("/equipment/{id}/ISAPI/AccessControl/RemoteControl/door/1", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(closeReq)))
                .andExpect(status().isOk());

        HikvisionDoorState stateClose = doorService.getDoorState(equipment, 1).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(1, stateClose.getStatus()); // normal / sleepy
    }

    @Test
    @DisplayName("US1 - Happy Path: PUT RemoteControl/door/65535 aplica a todas as portas")
    void testRemoteControlAllDoors() throws Exception {
        // Inicializa portas 1 e 2
        doorService.saveDoorState(equipment, HikvisionDoorState.builder().doorId(1).status(1).build());
        doorService.saveDoorState(equipment, HikvisionDoorState.builder().doorId(2).status(1).build());

        HikvisionRemoteControlDoorDTO request = HikvisionRemoteControlDoorDTO.builder()
                .remoteControlDoor(HikvisionRemoteControlDoorDTO.RemoteControlDoorData.builder()
                        .cmd("alwaysOpen")
                        .build())
                .build();

        mockMvc.perform(put("/equipment/{id}/ISAPI/AccessControl/RemoteControl/door/65535", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode", is(1)));

        org.junit.jupiter.api.Assertions.assertEquals(2, doorService.getDoorState(equipment, 1).orElseThrow().getStatus());
        org.junit.jupiter.api.Assertions.assertEquals(2, doorService.getDoorState(equipment, 2).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("US1/US2 - Exception 1: Comando desconhecido retorna badParameters")
    void testRemoteControlInvalidCommand() throws Exception {
        HikvisionRemoteControlDoorDTO request = HikvisionRemoteControlDoorDTO.builder()
                .remoteControlDoor(HikvisionRemoteControlDoorDTO.RemoteControlDoorData.builder()
                        .cmd("invalidCmd")
                        .build())
                .build();

        mockMvc.perform(put("/equipment/{id}/ISAPI/AccessControl/RemoteControl/door/1", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode", is("badParameters")));
    }

    @Test
    @DisplayName("US1/US2 - Exception 2: ID de porta inválido (<1 ou >65535) retorna badParameters")
    void testRemoteControlInvalidDoorId() throws Exception {
        HikvisionRemoteControlDoorDTO request = HikvisionRemoteControlDoorDTO.builder()
                .remoteControlDoor(HikvisionRemoteControlDoorDTO.RemoteControlDoorData.builder()
                        .cmd("open")
                        .build())
                .build();

        mockMvc.perform(put("/equipment/{id}/ISAPI/AccessControl/RemoteControl/door/0", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subStatusCode", is("badParameters")));
    }

    @Test
    @DisplayName("US1/US2 - Exception 3: Equipamento desligado (offline) retorna 503 Service Unavailable")
    void testRemoteControlEquipmentOffline() throws Exception {
        when(simulationEngineService.isRunning(equipment.getId())).thenReturn(false);

        HikvisionRemoteControlDoorDTO request = HikvisionRemoteControlDoorDTO.builder()
                .remoteControlDoor(HikvisionRemoteControlDoorDTO.RemoteControlDoorData.builder()
                        .cmd("open")
                        .build())
                .build();

        mockMvc.perform(put("/equipment/{id}/ISAPI/AccessControl/RemoteControl/door/1", equipment.getId())
                        .header("Authorization", basicAuthHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    @DisplayName("US2 - Happy Path: GET AcsWorkStatus retorna doorStatus refletindo a memória das portas")
    void testGetAcsWorkStatus() throws Exception {
        // Inicializa porta com alwaysOpen (status 2)
        doorService.executeRemoteControl(equipment, 1, "alwaysOpen");

        mockMvc.perform(get("/equipment/{id}/ISAPI/AccessControl/AcsWorkStatus", equipment.getId())
                        .header("Authorization", basicAuthHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.AcsWorkStatus.doorStatus", hasSize(1)))
                .andExpect(jsonPath("$.AcsWorkStatus.doorStatus[0]", is(2)));
    }
}
