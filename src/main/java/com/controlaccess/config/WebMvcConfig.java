package com.controlaccess.config;

import com.controlaccess.interceptors.controlId.ControlIdSessionInterceptor;
import com.controlaccess.interceptors.hikvision.HikvisionAuthInterceptor;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.services.controlId.ControlIdSessionManager;
import com.controlaccess.services.hikvision.HikvisionAuthService;
import com.controlaccess.services.hikvision.HikvisionSecurityContextManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final ControlIdSessionManager sessionManager;
    private final HikvisionAuthService hikvisionAuthService;
    private final HikvisionSecurityContextManager hikvisionSecurityContextManager;
    private final EquipmentRepository equipmentRepository;
    private final SimulationEngineService simulationEngineService;

    public WebMvcConfig(ObjectProvider<ControlIdSessionManager> sessionManagerProvider,
                        ObjectProvider<HikvisionAuthService> hikvisionAuthServiceProvider,
                        ObjectProvider<HikvisionSecurityContextManager> securityContextManagerProvider,
                        ObjectProvider<EquipmentRepository> equipmentRepositoryProvider,
                        ObjectProvider<SimulationEngineService> simulationEngineServiceProvider) {
        this.sessionManager = sessionManagerProvider.getIfAvailable();
        this.hikvisionAuthService = hikvisionAuthServiceProvider.getIfAvailable();
        this.hikvisionSecurityContextManager = securityContextManagerProvider.getIfAvailable();
        this.equipmentRepository = equipmentRepositoryProvider.getIfAvailable();
        this.simulationEngineService = simulationEngineServiceProvider.getIfAvailable();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        if (sessionManager != null) {
            registry.addInterceptor(new ControlIdSessionInterceptor(sessionManager))
                    .addPathPatterns("/equipment/*/**/*.fcgi")
                    .excludePathPatterns("/equipment/*/login.fcgi");
        }
        if (hikvisionAuthService != null && hikvisionSecurityContextManager != null && equipmentRepository != null && simulationEngineService != null) {
            registry.addInterceptor(new HikvisionAuthInterceptor(hikvisionAuthService, hikvisionSecurityContextManager, equipmentRepository, simulationEngineService))
                    .addPathPatterns("/equipment/hikvision/**", "/equipment/*/ISAPI/**", "/ISAPI/**");
        }
    }
}
