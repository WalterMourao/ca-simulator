package com.controlaccess.services;

import com.controlaccess.repositories.AccessLogRepository;
import com.controlaccess.repositories.ScriptExecutionLogRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
public class LogCleanupService {

    private final SettingsService settingsService;
    private final AccessLogRepository accessLogRepository;
    private final ScriptExecutionLogRepository scriptExecutionLogRepository;

    public LogCleanupService(
            SettingsService settingsService,
            AccessLogRepository accessLogRepository,
            ScriptExecutionLogRepository scriptExecutionLogRepository) {
        this.settingsService = settingsService;
        this.accessLogRepository = accessLogRepository;
        this.scriptExecutionLogRepository = scriptExecutionLogRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void onApplicationReady() {
        executeCleanup("startup");
    }

    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void cleanupOldLogs() {
        executeCleanup("scheduled");
    }

    private void executeCleanup(String trigger) {
        try {
            int retentionDays = settingsService.getLogRetentionDays();
            LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
            long deletedAccessLogs = accessLogRepository.deleteByTimestampBefore(cutoff);
            long deletedScriptLogs = scriptExecutionLogRepository.deleteByExecutionTimeBefore(cutoff);
            log.info(
                    "Limpeza de logs ({}) concluída: retenção={} dias, corte={}, accessLogsRemovidos={}, scriptLogsRemovidos={}",
                    trigger, retentionDays, cutoff, deletedAccessLogs, deletedScriptLogs);
        } catch (Exception e) {
            // Isolate cleanup failures so neither application startup nor future midnight schedules are disrupted.
            log.error("Erro ao executar limpeza de logs ({}): {}", trigger, e.getMessage(), e);
        }
    }
}
