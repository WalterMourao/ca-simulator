package com.controlaccess.config;

import com.controlaccess.interceptors.controlId.ControlIdSessionInterceptor;
import com.controlaccess.services.controlId.ControlIdSessionManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired(required = false)
    private ControlIdSessionManager sessionManager;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        if (sessionManager != null) {
            registry.addInterceptor(new ControlIdSessionInterceptor(sessionManager))
                    .addPathPatterns("/equipment/**")
                    .excludePathPatterns("/equipment/*/login.fcgi");
        }
    }
}
