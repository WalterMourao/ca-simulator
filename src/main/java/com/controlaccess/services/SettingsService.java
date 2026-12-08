package com.controlaccess.services;

import com.controlaccess.models.GlobalConfiguration;
import com.controlaccess.repositories.GlobalConfigurationRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SettingsService {

    public static final String MAX_THREADS_KEY = "MAX_THREADS";
    public static final int DEFAULT_MAX_THREADS = 5;
    public static final String LOG_RETENTION_DAYS_KEY = "LOG_RETENTION_DAYS";
    public static final int DEFAULT_LOG_RETENTION_DAYS = 7;

    private final GlobalConfigurationRepository globalConfigurationRepository;

    public SettingsService(GlobalConfigurationRepository globalConfigurationRepository) {
        this.globalConfigurationRepository = globalConfigurationRepository;
    }

    @PostConstruct
    public void init() {
        ensureDefault(MAX_THREADS_KEY, String.valueOf(DEFAULT_MAX_THREADS));
        ensureDefault(LOG_RETENTION_DAYS_KEY, String.valueOf(DEFAULT_LOG_RETENTION_DAYS));
    }

    public int getMaxThreads() {
        return getPositiveIntConfig(MAX_THREADS_KEY, DEFAULT_MAX_THREADS);
    }

    public void setMaxThreads(int maxThreads) {
        if (maxThreads <= 0) {
            throw new IllegalArgumentException("Max threads must be greater than 0");
        }
        globalConfigurationRepository.save(new GlobalConfiguration(MAX_THREADS_KEY, String.valueOf(maxThreads)));
    }

    public int getLogRetentionDays() {
        return getPositiveIntConfig(LOG_RETENTION_DAYS_KEY, DEFAULT_LOG_RETENTION_DAYS);
    }

    public void setLogRetentionDays(int retentionDays) {
        if (retentionDays <= 0) {
            throw new IllegalArgumentException("O período de retenção de logs deve ser maior que zero.");
        }
        globalConfigurationRepository.save(new GlobalConfiguration(LOG_RETENTION_DAYS_KEY, String.valueOf(retentionDays)));
    }

    private void ensureDefault(String key, String defaultValue) {
        if (globalConfigurationRepository.findById(key).isEmpty()) {
            globalConfigurationRepository.save(new GlobalConfiguration(key, defaultValue));
        }
    }

    // Falls back to the default when missing, non-numeric, or <= 0 so corrupted DB values never break startup or cleanup.
    private int getPositiveIntConfig(String key, int defaultValue) {
        Optional<GlobalConfiguration> config = globalConfigurationRepository.findById(key);
        if (config.isEmpty()) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(config.get().getConfigValue());
            return parsed > 0 ? parsed : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
