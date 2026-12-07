package com.controlaccess.controllers.hikvision;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.AccessLogRepository;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionPersonRepository;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionAuthService;
import com.controlaccess.services.hikvision.HikvisionSecurityContextManager;
import com.controlaccess.interceptors.hikvision.HikvisionAuthInterceptor;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Base64;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

public class HikvisionAuthInterceptorTest extends com.controlaccess.e2e.BaseE2ETest {

    @MockBean
    private EquipmentRepository equipmentRepository;

    @MockBean
    private SimulationEngineService simulationEngineService;

    @MockBean
    private HikvisionPersonRepository personRepository;

    @MockBean
    private AccessLogRepository accessLogRepository;

    @Autowired
    private HikvisionAuthService authService;

    @Autowired
    private HikvisionSecurityContextManager securityContextManager;

    private Long equipmentId = 50L;
    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(equipmentId);
        equipment.setName("Hikvision Facial Terminal");
        equipment.setBrand(EquipmentBrand.HIKVISION);
        // Default credentials: admin / admin12345

        when(equipmentRepository.findById(equipmentId)).thenReturn(Optional.of(equipment));
        when(simulationEngineService.isRunning(equipmentId)).thenReturn(true);

        securityContextManager.resetContext(equipmentId);
    }

    @Test
    void shouldReturn401AndChallengeWhenUnauthenticated() {
        // Exception Test 1: Unauthenticated request
        String endpoint = "/equipment/hikvision/" + equipmentId + "/api/resource/v1/person/single/add";
        APIResponse response = post(endpoint, "{\"personCode\":\"123\",\"personName\":\"John\"}");

        assertEquals(401, response.status());
        String wwwAuth = response.headers().get("www-authenticate");
        assertNotNull(wwwAuth);
        assertTrue(wwwAuth.contains("Digest"));
        assertTrue(wwwAuth.contains("realm=\"Hikvision\""));
        assertTrue(wwwAuth.contains("nonce="));
        assertTrue(wwwAuth.contains("qop=\"auth\""));

        String body = response.text();
        assertTrue(body.contains("\"subStatusCode\":\"badAuthorization\""));
        assertTrue(body.contains("\"lockStatus\":\"unlock\""));
        assertTrue(body.contains("\"retryTimes\":5"));
    }

    @Test
    void shouldAuthenticateWithBasicCredentials() {
        // Happy Path: Basic Authentication
        String endpoint = "/equipment/hikvision/" + equipmentId + "/api/resource/v1/person/single/add";
        String basicAuth = "Basic " + Base64.getEncoder().encodeToString("admin:admin12345".getBytes());

        RequestOptions options = RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setHeader("Authorization", basicAuth)
                .setData("{\"personCode\":\"123\",\"personName\":\"John\"}");

        APIResponse response = apiContext.post(endpoint, options);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("\"code\":\"0\""));
    }

    @Test
    void shouldAuthenticateWithValidDigest() {
        // Happy Path: Digest Authentication
        String endpoint = "/equipment/hikvision/" + equipmentId + "/api/resource/v1/person/single/add";

        // 1. Initial request to obtain nonce
        APIResponse challengeResponse = post(endpoint, "{}");
        assertEquals(401, challengeResponse.status());
        String wwwAuth = challengeResponse.headers().get("www-authenticate");

        String nonce = null;
        for (String part : wwwAuth.split(",")) {
            part = part.trim();
            if (part.startsWith("nonce=\"")) {
                nonce = part.substring(7, part.length() - 1);
                break;
            }
        }
        assertNotNull(nonce);

        // 2. Compute digest
        String username = "admin";
        String password = "admin12345";
        String realm = "Hikvision";
        String method = "POST";
        String uri = endpoint;
        String qop = "auth";
        String nc = "00000001";
        String cnonce = "c12345";

        String ha1 = authService.md5(username + ":" + realm + ":" + password);
        String ha2 = authService.md5(method + ":" + uri);
        String responseDigest = authService.md5(ha1 + ":" + nonce + ":" + nc + ":" + cnonce + ":" + qop + ":" + ha2);

        String digestHeader = String.format("Digest username=\"%s\", realm=\"%s\", nonce=\"%s\", uri=\"%s\", response=\"%s\", qop=%s, nc=%s, cnonce=\"%s\"",
                username, realm, nonce, uri, responseDigest, qop, nc, cnonce);

        RequestOptions options = RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setHeader("Authorization", digestHeader)
                .setData("{\"personCode\":\"123\",\"personName\":\"John\"}");

        APIResponse authResponse = apiContext.post(endpoint, options);
        assertEquals(200, authResponse.status());
        assertTrue(authResponse.text().contains("\"code\":\"0\""));
    }

    @Test
    void shouldRejectInvalidCredentialsAndDecrementRetries() {
        // Exception Test 2: Invalid password
        String endpoint = "/equipment/hikvision/" + equipmentId + "/api/resource/v1/person/single/add";
        String invalidBasic = "Basic " + Base64.getEncoder().encodeToString("admin:wrongpassword".getBytes());

        RequestOptions options = RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setHeader("Authorization", invalidBasic)
                .setData("{\"personCode\":\"123\",\"personName\":\"John\"}");

        APIResponse response = apiContext.post(endpoint, options);
        assertEquals(401, response.status());
        assertTrue(response.text().contains("\"retryTimes\":4"));
        assertTrue(response.text().contains("\"lockStatus\":\"unlock\""));
    }

    @Test
    void shouldLockoutUserAfterFiveFailedAttempts() {
        // Exception Test 3: Progressive lockout
        String endpoint = "/equipment/hikvision/" + equipmentId + "/api/resource/v1/person/single/add";
        String invalidBasic = "Basic " + Base64.getEncoder().encodeToString("admin:wrongpassword".getBytes());

        RequestOptions options = RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setHeader("Authorization", invalidBasic)
                .setData("{\"personCode\":\"123\",\"personName\":\"John\"}");

        for (int i = 1; i <= 5; i++) {
            APIResponse resp = apiContext.post(endpoint, options);
            assertEquals(401, resp.status());
        }

        // 6th attempt -> must be locked
        APIResponse lockedResp = apiContext.post(endpoint, options);
        assertEquals(401, lockedResp.status());
        assertTrue(lockedResp.text().contains("\"lockStatus\":\"lock\""));
        assertTrue(lockedResp.text().contains("\"retryTimes\":0"));
        assertTrue(lockedResp.text().contains("\"resLockTime\":"));

        // Even with correct password, request must be rejected while locked
        String validBasic = "Basic " + Base64.getEncoder().encodeToString("admin:admin12345".getBytes());
        RequestOptions validOptions = RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setHeader("Authorization", validBasic)
                .setData("{\"personCode\":\"123\",\"personName\":\"John\"}");

        APIResponse rejectedWhileLocked = apiContext.post(endpoint, validOptions);
        assertEquals(401, rejectedWhileLocked.status());
        assertTrue(rejectedWhileLocked.text().contains("\"lockStatus\":\"lock\""));
    }

    @Test
    void shouldReturn503WhenSimulationNotRunning() {
        // Exception Test 4: Equipment simulation stopped
        when(simulationEngineService.isRunning(equipmentId)).thenReturn(false);

        String endpoint = "/equipment/hikvision/" + equipmentId + "/api/resource/v1/person/single/add";
        String basicAuth = "Basic " + Base64.getEncoder().encodeToString("admin:admin12345".getBytes());

        RequestOptions options = RequestOptions.create()
                .setHeader("Content-Type", "application/json")
                .setHeader("Authorization", basicAuth)
                .setData("{\"personCode\":\"123\",\"personName\":\"John\"}");

        APIResponse response = apiContext.post(endpoint, options);
        assertEquals(503, response.status());
    }

    @Test
    void shouldExtractEquipmentIdFromDifferentUriPatternsAndParameters() {
        HikvisionAuthInterceptor interceptor = new HikvisionAuthInterceptor(
                authService, securityContextManager, equipmentRepository, simulationEngineService);

        // 1. Direct URI like /equipment/534/ISAPI/AccessControl/UserInfo/Delete
        MockHttpServletRequest req1 = new MockHttpServletRequest("PUT", "/equipment/534/ISAPI/AccessControl/UserInfo/Delete");
        assertEquals(534L, interceptor.extractEquipmentId(req1));

        // 2. URI with /equipment/hikvision/{id}/...
        MockHttpServletRequest req2 = new MockHttpServletRequest("POST", "/equipment/hikvision/42/api/test");
        assertEquals(42L, interceptor.extractEquipmentId(req2));

        // 3. Fallback when pathVariables attribute is present
        MockHttpServletRequest req3 = new MockHttpServletRequest("GET", "/some/other/path");
        req3.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of("id", "100"));
        assertEquals(100L, interceptor.extractEquipmentId(req3));

        // 4. Query param devIndex
        MockHttpServletRequest req4 = new MockHttpServletRequest("GET", "/ISAPI/AccessControl/capabilities");
        req4.setParameter("devIndex", "200");
        assertEquals(200L, interceptor.extractEquipmentId(req4));

        // 5. URI without equipment pattern and without devIndex
        MockHttpServletRequest req5 = new MockHttpServletRequest("GET", "/ISAPI/AccessControl/capabilities");
        assertNull(interceptor.extractEquipmentId(req5));
    }
}
