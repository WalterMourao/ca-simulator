package com.controlaccess.interceptors;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.services.EquipmentLoggingService;
import com.controlaccess.services.EquipmentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;

public class EquipmentLoggingInterceptor implements HandlerInterceptor {

    private final EquipmentLoggingService loggingService;
    private final EquipmentService equipmentService;

    public EquipmentLoggingInterceptor(EquipmentLoggingService loggingService, EquipmentService equipmentService) {
        this.loggingService = loggingService;
        this.equipmentService = equipmentService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Long equipmentId = extractEquipmentId(request);
        if (equipmentId != null) {
            request.setAttribute("equipmentStartTime", System.currentTimeMillis());
            request.setAttribute("loggingEquipmentId", equipmentId);

            EquipmentBrand brand = resolveBrand(request, equipmentId);
            request.setAttribute("loggingEquipmentBrand", brand);

            String uri = request.getRequestURI();
            String method = request.getMethod();
            String query = request.getQueryString() != null ? "?" + request.getQueryString() : "";

            loggingService.writeLog(equipmentId, brand, "INFO", "Requisição recebida: " + method + " " + uri + query);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Long equipmentId = (Long) request.getAttribute("loggingEquipmentId");
        if (equipmentId != null) {
            EquipmentBrand brand = (EquipmentBrand) request.getAttribute("loggingEquipmentBrand");
            Long startTime = (Long) request.getAttribute("equipmentStartTime");
            long duration = (startTime != null) ? (System.currentTimeMillis() - startTime) : 0;
            int status = response.getStatus();
            String uri = request.getRequestURI();
            String method = request.getMethod();

            String statusMessage = "Resposta enviada: " + method + " " + uri + " - Status " + status + " (" + duration + "ms)";
            if (ex != null) {
                statusMessage += " - Exceção: " + ex.getMessage();
                loggingService.writeLog(equipmentId, brand, "ERROR", statusMessage);
            } else {
                loggingService.writeLog(equipmentId, brand, "INFO", statusMessage);
            }
        }
    }

    private EquipmentBrand resolveBrand(HttpServletRequest request, Long equipmentId) {
        String uri = request.getRequestURI();
        if (uri.contains("/hikvision/")) {
            return EquipmentBrand.HIKVISION;
        }
        try {
            Equipment equipment = equipmentService.findById(equipmentId);
            if (equipment != null && equipment.getBrand() != null) {
                return equipment.getBrand();
            }
        } catch (Exception ignored) {
        }
        return uri.contains("/hikvision") ? EquipmentBrand.HIKVISION : EquipmentBrand.CONTROL_ID;
    }

    private Long extractEquipmentId(HttpServletRequest request) {
        @SuppressWarnings("unchecked")
        Map<String, String> pathVariables = (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (pathVariables != null && pathVariables.containsKey("id")) {
            try {
                return Long.parseLong(pathVariables.get("id"));
            } catch (NumberFormatException ignored) {
            }
        }

        // Fallback: extract from URI pattern /equipment/{id}/... or /equipment/hikvision/{id}/...
        String uri = request.getRequestURI();
        if (uri.startsWith("/equipment/hikvision/")) {
            String sub = uri.substring("/equipment/hikvision/".length());
            int slashIdx = sub.indexOf('/');
            String idStr = slashIdx > 0 ? sub.substring(0, slashIdx) : sub;
            try {
                return Long.parseLong(idStr);
            } catch (NumberFormatException ignored) {
            }
        } else if (uri.startsWith("/equipment/")) {
            String sub = uri.substring("/equipment/".length());
            int slashIdx = sub.indexOf('/');
            String idStr = slashIdx > 0 ? sub.substring(0, slashIdx) : sub;
            try {
                return Long.parseLong(idStr);
            } catch (NumberFormatException ignored) {
            }
        }

        return null;
    }
}
