package com.controlaccess.config;

import com.controlaccess.interceptors.EquipmentLoggingInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class EquipmentLoggingWebMvcConfig implements WebMvcConfigurer {

    private final org.springframework.beans.factory.ObjectProvider<com.controlaccess.services.EquipmentLoggingService> loggingServiceProvider;
    private final org.springframework.beans.factory.ObjectProvider<com.controlaccess.services.EquipmentService> equipmentServiceProvider;

    public EquipmentLoggingWebMvcConfig(org.springframework.beans.factory.ObjectProvider<com.controlaccess.services.EquipmentLoggingService> loggingServiceProvider,
                                       org.springframework.beans.factory.ObjectProvider<com.controlaccess.services.EquipmentService> equipmentServiceProvider) {
        this.loggingServiceProvider = loggingServiceProvider;
        this.equipmentServiceProvider = equipmentServiceProvider;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        com.controlaccess.services.EquipmentLoggingService loggingService = loggingServiceProvider.getIfAvailable();
        com.controlaccess.services.EquipmentService equipmentService = equipmentServiceProvider.getIfAvailable();
        if (loggingService != null && equipmentService != null) {
            registry.addInterceptor(new EquipmentLoggingInterceptor(loggingService, equipmentService))
                    .addPathPatterns("/equipment/**");
        }
    }
}
