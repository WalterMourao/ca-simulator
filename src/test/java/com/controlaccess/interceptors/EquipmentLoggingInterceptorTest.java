package com.controlaccess.interceptors;

import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.services.EquipmentLoggingService;
import com.controlaccess.services.EquipmentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

public class EquipmentLoggingInterceptorTest {

    private EquipmentLoggingService loggingService;
    private EquipmentService equipmentService;
    private EquipmentLoggingInterceptor interceptor;

    @BeforeEach
    void setUp() {
        loggingService = Mockito.mock(EquipmentLoggingService.class);
        equipmentService = Mockito.mock(EquipmentService.class);
        interceptor = new EquipmentLoggingInterceptor(loggingService, equipmentService);
    }

    @Test
    void testPreHandleAndAfterCompletionForControlId() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/equipment/1/login.fcgi");
        request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of("id", "1"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(200);

        boolean result = interceptor.preHandle(request, response, new Object());
        assertTrue(result);
        verify(loggingService).writeLog(eq(1L), eq(EquipmentBrand.CONTROL_ID), eq("INFO"), contains("POST /equipment/1/login.fcgi"));

        interceptor.afterCompletion(request, response, new Object(), null);
        verify(loggingService).writeLog(eq(1L), eq(EquipmentBrand.CONTROL_ID), eq("INFO"), contains("Status 200"));
    }

    @Test
    void testPreHandleAndAfterCompletionForHikvision() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/equipment/hikvision/2/api/v1/person");
        request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of("id", "2"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(200);

        boolean result = interceptor.preHandle(request, response, new Object());
        assertTrue(result);
        verify(loggingService).writeLog(eq(2L), eq(EquipmentBrand.HIKVISION), eq("INFO"), contains("POST /equipment/hikvision/2/api/v1/person"));

        interceptor.afterCompletion(request, response, new Object(), null);
        verify(loggingService).writeLog(eq(2L), eq(EquipmentBrand.HIKVISION), eq("INFO"), contains("Status 200"));
    }

    @Test
    void testExceptionLoggedOnAfterCompletion() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/equipment/1/system/info.fcgi");
        request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of("id", "1"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(500);

        interceptor.preHandle(request, response, new Object());
        interceptor.afterCompletion(request, response, new Object(), new RuntimeException("Simulated failure"));

        verify(loggingService).writeLog(eq(1L), eq(EquipmentBrand.CONTROL_ID), eq("ERROR"), contains("Exceção: Simulated failure"));
    }
}
