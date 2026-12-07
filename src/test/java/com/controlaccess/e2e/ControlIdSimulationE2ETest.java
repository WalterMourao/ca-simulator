package com.controlaccess.e2e;

import com.controlaccess.models.Equipment;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.repositories.AccessLogRepository;
import com.controlaccess.repositories.controlId.UserSchemaRepository;

import com.controlaccess.models.controlId.User;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ControlIdSimulationE2ETest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private EquipmentRepository equipmentRepository;
    
    @Autowired
    private SimulationEngineService simulationEngineService;

    @Autowired
    private UserSchemaRepository userSchemaRepository;


    @Autowired
    private AccessLogRepository accessLogRepository;



    private Equipment equipment;

    private int getFreePort() {
        try (java.net.ServerSocket socket = new java.net.ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (java.io.IOException e) {
            return 30000 + (int)(Math.random() * 10000);
        }
    }

    @BeforeEach
    void setUp() {
        

        accessLogRepository.deleteAll();
        equipmentRepository.deleteAll();


        equipment = new Equipment();
        equipment.setName("Catraca Teste");
        equipment.setBrand(com.controlaccess.models.EquipmentBrand.CONTROL_ID);
        equipment.setPort(getFreePort());
        equipment.setType(com.controlaccess.models.EquipmentType.TURNSTILE);
        equipment = equipmentRepository.save(equipment);
    }
    

    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        if (equipment != null && equipment.getId() != null) {
            simulationEngineService.stopSimulation(equipment.getId());
        }
    }
    
    private String loginAndGetSession(Long equipmentId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String loginPayload = "{ \"login\": \"admin\", \"password\": \"admin\" }";
        HttpEntity<String> loginRequest = new HttpEntity<>(loginPayload, headers);
        ResponseEntity<java.util.Map> loginResponse = restTemplate.postForEntity("/equipment/" + equipmentId + "/login.fcgi", loginRequest, java.util.Map.class);
        assertThat(loginResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        return (String) loginResponse.getBody().get("session");
    }

    @Test
    void testCreateUserPersistence() {
        simulationEngineService.startSimulation(equipment.getId());
        String session = loginAndGetSession(equipment.getId());
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String jsonPayload = "{ \"object\": \"users\", \"values\": [ { \"name\": \"Maria\", \"registration\": \"987\" } ] }";
        HttpEntity<String> request = new HttpEntity<>(jsonPayload, headers);
        
        ResponseEntity<String> response = restTemplate.postForEntity("/equipment/" + equipment.getId() + "/create_objects.fcgi?session=" + session, request, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        
        List<User> users = userSchemaRepository.findAll(equipment);
        assertThat(users).hasSize(1);
        assertThat(users.get(0).getName()).isEqualTo("Maria");
        assertThat(users.get(0).getDocument()).isEqualTo("987");
    }

    @Test
    void testApiInfoWhenActive() {
        simulationEngineService.startSimulation(equipment.getId());
        String session = loginAndGetSession(equipment.getId());
        
        ResponseEntity<String> response = restTemplate.getForEntity("/equipment/" + equipment.getId() + "/system/info.fcgi?session=" + session, String.class);
        
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Simulator Control iD");
    }
}
