package com.controlaccess.services;

import com.controlaccess.models.GlobalConfiguration;
import com.controlaccess.repositories.GlobalConfigurationRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SettingsService {

    private final GlobalConfigurationRepository globalConfigurationRepository;

    public SettingsService(GlobalConfigurationRepository globalConfigurationRepository) {
        this.globalConfigurationRepository = globalConfigurationRepository;
    }

    @PostConstruct
    public void init() {
        if (globalConfigurationRepository.findById("MAX_THREADS").isEmpty()) {
            globalConfigurationRepository.save(new GlobalConfiguration("MAX_THREADS", "5"));
        }
    }

    public int getMaxThreads() {
        Optional<GlobalConfiguration> config = globalConfigurationRepository.findById("MAX_THREADS");
        if (config.isPresent()) {
            try {
                return Integer.parseInt(config.get().getConfigValue());
            } catch (NumberFormatException e) {
                return 5;
            }
        }
        return 5;
    }

    public void setMaxThreads(int maxThreads) {
        if (maxThreads <= 0) {
            throw new IllegalArgumentException("Max threads must be greater than 0");
        }
        GlobalConfiguration config = new GlobalConfiguration("MAX_THREADS", String.valueOf(maxThreads));
        globalConfigurationRepository.save(config);
    }
}
