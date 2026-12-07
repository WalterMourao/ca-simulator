package com.controlaccess.services.impl;

import com.controlaccess.dto.ScriptExecutionResultDTO;
import com.controlaccess.models.GroovyScript;
import com.controlaccess.models.ScriptExecutionLog;
import com.controlaccess.repositories.GroovyScriptRepository;
import com.controlaccess.repositories.ScriptExecutionLogRepository;
import com.controlaccess.services.GroovyScriptExecutionService;
import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class GroovyScriptExecutionServiceImpl implements GroovyScriptExecutionService {

    private final GroovyScriptRepository scriptRepository;
    private final ScriptExecutionLogRepository logRepository;
    private final ThreadPoolTaskScheduler taskScheduler;
    private final ApplicationContext applicationContext;

    private final Map<Long, ScheduledFuture<?>> scheduledTasks = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public ScriptExecutionResultDTO executeScript(Long scriptId) {
        GroovyScript script = scriptRepository.findById(scriptId)
                .orElseThrow(() -> new IllegalArgumentException("Script não encontrado com ID: " + scriptId));

        ScriptExecutionResultDTO result = executeCodeInternal(script.getCode(), script.getName(), "IMMEDIATE");

        script.setLastExecutionStatus(result.getStatus());
        script.setLastExecutionTime(result.getExecutionTime());
        scriptRepository.save(script);

        saveLog(scriptId, script.getName(), "IMMEDIATE", result);
        return result;
    }

    @Override
    public ScriptExecutionResultDTO executeCode(String code, String scriptName) {
        return executeCodeInternal(code, scriptName, "TEST");
    }

    @Override
    public synchronized void scheduleScript(GroovyScript script) {
        cancelScheduledScript(script.getId());

        if (!script.isEnabled() || !script.isPeriodicExecution()) {
            return;
        }

        Integer intervalSeconds = script.getPeriodicitySeconds();
        if (intervalSeconds == null || intervalSeconds <= 0) {
            log.warn("Script '{}' (id: {}) possui agendamento ativo mas periodicidade inválida: {}", 
                    script.getName(), script.getId(), intervalSeconds);
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        if (script.getEndDate() != null && now.isAfter(script.getEndDate())) {
            log.info("Script '{}' (id: {}) já ultrapassou a data final ({}), agendamento não ativado.", 
                    script.getName(), script.getId(), script.getEndDate());
            return;
        }

        Runnable task = () -> executeScheduledTask(script.getId());
        Duration period = Duration.ofSeconds(intervalSeconds);

        ScheduledFuture<?> future;
        if (script.getStartDate() != null && script.getStartDate().isAfter(now)) {
            Instant startInstant = script.getStartDate().atZone(java.time.ZoneId.systemDefault()).toInstant();
            future = taskScheduler.scheduleWithFixedDelay(task, startInstant, period);
        } else {
            future = taskScheduler.scheduleWithFixedDelay(task, period);
        }

        if (future != null) {
            scheduledTasks.put(script.getId(), future);
        }
        log.info("Script '{}' (id: {}) agendado com intervalo de {}s", script.getName(), script.getId(), intervalSeconds);
    }

    @Override
    public synchronized void cancelScheduledScript(Long scriptId) {
        ScheduledFuture<?> future = scheduledTasks.remove(scriptId);
        if (future != null) {
            future.cancel(false);
            log.info("Agendamento do script id: {} cancelado com sucesso", scriptId);
        }
    }

    private void executeScheduledTask(Long scriptId) {
        try {
            GroovyScript script = scriptRepository.findById(scriptId).orElse(null);
            if (script == null || !script.isEnabled() || !script.isPeriodicExecution()) {
                cancelScheduledScript(scriptId);
                return;
            }

            LocalDateTime now = LocalDateTime.now();
            if (script.getEndDate() != null && now.isAfter(script.getEndDate())) {
                log.info("Script '{}' (id: {}) atingiu a data de término ({}). Encerrando agendamento.", 
                        script.getName(), script.getId(), script.getEndDate());
                cancelScheduledScript(scriptId);
                return;
            }

            ScriptExecutionResultDTO result = executeCodeInternal(script.getCode(), script.getName(), "SCHEDULED");

            script.setLastExecutionStatus(result.getStatus());
            script.setLastExecutionTime(result.getExecutionTime());
            scriptRepository.save(script);

            saveLog(scriptId, script.getName(), "SCHEDULED", result);
        } catch (Exception e) {
            log.error("Erro na execução agendada do script id: {}", scriptId, e);
        }
    }

    private ScriptExecutionResultDTO executeCodeInternal(String code, String scriptName, String executionType) {
        LocalDateTime startTime = LocalDateTime.now();
        long startMs = System.currentTimeMillis();

        StringWriter outWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(outWriter);

        Binding binding = new Binding();
        binding.setProperty("out", printWriter);
        binding.setVariable("context", applicationContext);
        binding.setVariable("log", log);

        String status = "SUCCESS";
        String errorMessage = null;

        try {
            GroovyShell shell = new GroovyShell(binding);
            Object result = shell.evaluate(code);
            if (result != null) {
                printWriter.println(result.toString());
            }
        } catch (Throwable t) {
            status = "FAILURE";
            errorMessage = t.getMessage();
            printWriter.println("\n[ERRO]: " + t.toString());
            t.printStackTrace(printWriter);
        } finally {
            printWriter.flush();
        }

        long duration = System.currentTimeMillis() - startMs;

        return ScriptExecutionResultDTO.builder()
                .scriptName(scriptName)
                .status(status)
                .executionTime(startTime)
                .durationMs(duration)
                .output(outWriter.toString())
                .errorMessage(errorMessage)
                .build();
    }

    private void saveLog(Long scriptId, String scriptName, String executionType, ScriptExecutionResultDTO result) {
        try {
            ScriptExecutionLog execLog = ScriptExecutionLog.builder()
                    .scriptId(scriptId)
                    .scriptName(scriptName)
                    .executionType(executionType)
                    .status(result.getStatus())
                    .executionTime(result.getExecutionTime())
                    .durationMs(result.getDurationMs())
                    .outputMessage(result.getOutput())
                    .errorMessage(result.getErrorMessage())
                    .build();
            logRepository.save(execLog);
        } catch (Exception e) {
            log.error("Erro ao salvar log de execução do script id: {}", scriptId, e);
        }
    }
}
