package com.controlaccess.e2e;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.repositories.AccessLogRepository;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SimulationReviewE2ETest {

    @LocalServerPort
    private int localServerPort;

    @Autowired
    private SimulationEngineService simulationEngineService;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private AccessLogRepository accessLogRepository;

    private Equipment equipment;
    private int proxyPort = 28100;

    @BeforeEach
    void setUp() {
        // Clean up database
        accessLogRepository.deleteAll();
        equipmentRepository.deleteAll();

        // Create an equipment
        equipment = new Equipment();
        equipment.setName("Dual Mode Test Equipment");
        equipment.setBrand(EquipmentBrand.CONTROL_ID);
        equipment.setPort(proxyPort);
        equipment.setType(EquipmentType.TURNSTILE);
        equipment = equipmentRepository.save(equipment);
    }

    @AfterEach
    void tearDown() {
        simulationEngineService.stopSimulation(equipment.getId());
    }

    @Test
    void testDualModeSimulation() {
        // Initially no logs and simulation is not running
        assertThat(accessLogRepository.count()).isEqualTo(0);
        assertThat(simulationEngineService.isRunning(equipment.getId())).isFalse();

        // Start simulation
        boolean started = simulationEngineService.startSimulation(equipment.getId());
        assertThat(started).isTrue();
        assertThat(simulationEngineService.isRunning(equipment.getId())).isTrue();

        // Check passive mode: The proxy should respond
        TestRestTemplate restTemplate = new TestRestTemplate();
        
        // Authenticate first
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        org.springframework.http.HttpEntity<String> loginRequest = new org.springframework.http.HttpEntity<>("{ \"login\": \"admin\", \"password\": \"admin\" }", headers);
        ResponseEntity<java.util.Map> loginResponse = restTemplate.postForEntity("http://localhost:" + proxyPort + "/login.fcgi", loginRequest, java.util.Map.class);
        assertThat(loginResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        String session = (String) loginResponse.getBody().get("session");

        String url = "http://localhost:" + proxyPort + "/system/info.fcgi?session=" + session;
        
        ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
        
        // Assert passive mode succeeded
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Simulator Control iD");

        // Stop simulation and verify state
        simulationEngineService.stopSimulation(equipment.getId());
        assertThat(simulationEngineService.isRunning(equipment.getId())).isFalse();
    }
}
