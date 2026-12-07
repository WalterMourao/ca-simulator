package com.controlaccess.interceptors.controlId;

import com.controlaccess.services.controlId.ControlIdSessionManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;

public class ControlIdSessionInterceptor implements HandlerInterceptor {

    private final ControlIdSessionManager sessionManager;

    public ControlIdSessionInterceptor(ControlIdSessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // Only apply to .fcgi endpoints
        String uri = request.getRequestURI();
        if (!uri.endsWith(".fcgi")) {
            return true;
        }

        // Extract path variables
        @SuppressWarnings("unchecked")
        Map<String, String> pathVariables = (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (pathVariables == null || !pathVariables.containsKey("id")) {
            return true;
        }

        Long equipmentId;
        try {
            equipmentId = Long.parseLong(pathVariables.get("id"));
        } catch (NumberFormatException e) {
            return true;
        }

        // Get session from query param
        String session = request.getParameter("session");
        
        // Validate
        if (!sessionManager.isValidSession(session, equipmentId)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Unauthorized\", \"message\": \"Invalid or missing session\"}");
            return false;
        }

        return true;
    }
}
