package com.controlaccess.interceptors.hikvision;

import com.controlaccess.dto.hikvision.HikvisionAuthResponseStatus;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.hikvision.HikvisionAuthService;
import com.controlaccess.services.hikvision.HikvisionSecurityContext;
import com.controlaccess.services.hikvision.HikvisionSecurityContextManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HikvisionAuthInterceptor implements HandlerInterceptor {

    private final HikvisionAuthService authService;
    private final HikvisionSecurityContextManager securityContextManager;
    private final EquipmentRepository equipmentRepository;
    private final SimulationEngineService simulationEngineService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public HikvisionAuthInterceptor(HikvisionAuthService authService,
                                    HikvisionSecurityContextManager securityContextManager,
                                    EquipmentRepository equipmentRepository,
                                    SimulationEngineService simulationEngineService) {
        this.authService = authService;
        this.securityContextManager = securityContextManager;
        this.equipmentRepository = equipmentRepository;
        this.simulationEngineService = simulationEngineService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Long equipmentId = extractEquipmentId(request);
        if (equipmentId == null) {
            return true;
        }

        Equipment equipment = equipmentRepository.findById(equipmentId).orElse(null);
        if (equipment == null || !EquipmentBrand.HIKVISION.equals(equipment.getBrand())) {
            response.setStatus(HttpStatus.NOT_FOUND.value());
            return false;
        }

        if (!simulationEngineService.isRunning(equipmentId)) {
            response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
            return false;
        }

        HikvisionSecurityContext securityContext = securityContextManager.getContext(equipmentId);

        // Check if locked
        if (securityContext.isLocked()) {
            sendAuthFailedResponse(request, response, equipmentId, securityContext, true);
            return false;
        }

        String expectedUser = "admin";
        String expectedPassword = "admin12345";
        if (equipment.getConfiguration() != null && !equipment.getConfiguration().trim().isEmpty()) {
            try {
                JsonNode cfg = objectMapper.readTree(equipment.getConfiguration());
                if (cfg.has("username") && !cfg.get("username").asText().isEmpty()) {
                    expectedUser = cfg.get("username").asText();
                }
                if (cfg.has("password") && !cfg.get("password").asText().isEmpty()) {
                    expectedPassword = cfg.get("password").asText();
                }
            } catch (Exception ignored) {
            }
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || authHeader.trim().isEmpty()) {
            // Missing authentication info -> return 401 challenge without consuming retry attempts
            sendAuthChallengeResponse(request, response, equipmentId, securityContext);
            return false;
        }

        boolean authenticated = false;
        if (authHeader.startsWith("Basic ")) {
            authenticated = authService.validateBasicAuth(authHeader, expectedUser, expectedPassword);
        } else if (authHeader.startsWith("Digest ")) {
            authenticated = authService.validateDigestAuth(authHeader, request.getMethod(), expectedUser, expectedPassword, equipmentId);
        }

        if (authenticated) {
            securityContext.recordSuccess();
            return true;
        } else {
            securityContext.recordFailure();
            sendAuthFailedResponse(request, response, equipmentId, securityContext, securityContext.isLocked());
            return false;
        }
    }

    private static final Pattern EQUIPMENT_URI_PATTERN =
            Pattern.compile("/equipment/(?:hikvision/)?(\\d+)(?:/|$)");

    public Long extractEquipmentId(HttpServletRequest request) {
        @SuppressWarnings("unchecked")
        Map<String, String> pathVariables = (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (pathVariables != null && pathVariables.containsKey("id")) {
            try {
                return Long.parseLong(pathVariables.get("id"));
            } catch (NumberFormatException ignored) {
            }
        }

        // Fallback: extract directly from URI (e.g. /equipment/534/... or /equipment/hikvision/534/...)
        String uri = request.getRequestURI();
        if (uri != null) {
            Matcher matcher = EQUIPMENT_URI_PATTERN.matcher(uri);
            if (matcher.find()) {
                try {
                    return Long.parseLong(matcher.group(1));
                } catch (NumberFormatException ignored) {
                }
            }
        }

        String devIndex = request.getParameter("devIndex");
        if (devIndex != null && !devIndex.trim().isEmpty()) {
            try {
                return Long.parseLong(devIndex.trim());
            } catch (NumberFormatException ignored) {
            }
        }

        return null;
    }

    private void sendAuthChallengeResponse(HttpServletRequest request, HttpServletResponse response, Long equipmentId, HikvisionSecurityContext securityContext) throws IOException {
        String nonce = authService.generateNonce(equipmentId);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setHeader("WWW-Authenticate", String.format("Digest realm=\"%s\", nonce=\"%s\", qop=\"auth\", algorithm=\"MD5\"",
                authService.getRealm(), nonce));
        response.setContentType("application/json");

        HikvisionAuthResponseStatus status = HikvisionAuthResponseStatus.builder()
                .requestURL(request.getRequestURI())
                .statusCode(4)
                .statusString("Invalid Operation")
                .subStatusCode("badAuthorization")
                .errorCode(0x40000003L)
                .errorMsg("authentication failed")
                .lockStatus("unlock")
                .retryTimes(securityContext.getRemainingAttempts())
                .resLockTime(0)
                .build();

        response.getWriter().write(objectMapper.writeValueAsString(status));
    }

    private void sendAuthFailedResponse(HttpServletRequest request, HttpServletResponse response, Long equipmentId, HikvisionSecurityContext securityContext, boolean isLocked) throws IOException {
        String nonce = authService.generateNonce(equipmentId);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setHeader("WWW-Authenticate", String.format("Digest realm=\"%s\", nonce=\"%s\", qop=\"auth\", algorithm=\"MD5\"",
                authService.getRealm(), nonce));
        response.setContentType("application/json");

        HikvisionAuthResponseStatus status = HikvisionAuthResponseStatus.builder()
                .requestURL(request.getRequestURI())
                .statusCode(4)
                .statusString("Invalid Operation")
                .subStatusCode("badAuthorization")
                .errorCode(0x40000003L)
                .errorMsg("authentication failed")
                .lockStatus(isLocked ? "lock" : "unlock")
                .retryTimes(securityContext.getRemainingAttempts())
                .resLockTime(securityContext.getRemainingLockTimeSeconds())
                .build();

        response.getWriter().write(objectMapper.writeValueAsString(status));
    }
}
