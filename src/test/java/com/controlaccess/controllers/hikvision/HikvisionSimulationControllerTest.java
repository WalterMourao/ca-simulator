package com.controlaccess.controllers.hikvision;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.hikvision.HikvisionPerson;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionPersonRepository;
import com.controlaccess.repositories.AccessLogRepository;
import com.controlaccess.services.SimulationEngineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.Base64;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class HikvisionSimulationControllerTest extends com.controlaccess.e2e.BaseE2ETest {

    @MockBean
    private EquipmentRepository equipmentRepository;

    @MockBean
    private SimulationEngineService simulationEngineService;

    @MockBean
    private HikvisionPersonRepository personRepository;

    @MockBean
    private AccessLogRepository accessLogRepository;

    private Equipment eq;
    private String authHeader;

    @BeforeEach
    void setUp() {
        eq = new Equipment();
        eq.setId(10L);
        eq.setBrand(EquipmentBrand.HIKVISION);

        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(eq));
        when(simulationEngineService.isRunning(10L)).thenReturn(true);

        authHeader = "Basic " + Base64.getEncoder().encodeToString("admin:admin12345".getBytes());
    }

    private APIResponse postWithAuth(String endpoint, String json) {
        RequestOptions options = RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setHeader("Authorization", authHeader)
                .setData(json);
        return apiContext.post(endpoint, options);
    }

    @Test
    void testAddPerson() throws Exception {
        String json = "{\"personCode\":\"123\", \"personName\":\"Joao\"}";

        APIResponse response = postWithAuth("/equipment/hikvision/10/api/resource/v1/person/single/add", json);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("0"));

        verify(personRepository, times(1)).save(any(HikvisionPerson.class));
    }

    @Test
    void testAddPersonMissingPersonCode() throws Exception {
        String json = "{\"personName\":\"Joao\"}";

        APIResponse response = postWithAuth("/equipment/hikvision/10/api/resource/v1/person/single/add", json);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("10001"));
        assertTrue(response.text().contains("Parameter Error: missing personCode"));
    }

    @Test
    void testAddPersonMissingPersonName() throws Exception {
        String json = "{\"personCode\":\"123\"}";

        APIResponse response = postWithAuth("/equipment/hikvision/10/api/resource/v1/person/single/add", json);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("10001"));
        assertTrue(response.text().contains("Parameter Error: missing personName"));
    }

    @Test
    void testUpdatePersonMissingPersonCode() throws Exception {
        String json = "{\"personName\":\"Joao\"}";

        APIResponse response = postWithAuth("/equipment/hikvision/10/api/resource/v1/person/single/update", json);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("10001"));
        assertTrue(response.text().contains("Parameter Error: missing personCode"));
    }
}
