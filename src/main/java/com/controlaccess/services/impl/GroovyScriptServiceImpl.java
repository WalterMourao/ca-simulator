package com.controlaccess.services.impl;

import com.controlaccess.dto.GroovyScriptFormDTO;
import com.controlaccess.models.GroovyScript;
import com.controlaccess.models.ScriptExecutionLog;
import com.controlaccess.repositories.GroovyScriptRepository;
import com.controlaccess.repositories.ScriptExecutionLogRepository;
import com.controlaccess.services.GroovyScriptExecutionService;
import com.controlaccess.services.GroovyScriptService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class GroovyScriptServiceImpl implements GroovyScriptService {

    private final GroovyScriptRepository scriptRepository;
    private final ScriptExecutionLogRepository logRepository;
    private final GroovyScriptExecutionService executionService;

    @Override
    public List<GroovyScript> findAll() {
        return scriptRepository.findAll();
    }

    @Override
    public Optional<GroovyScript> findById(Long id) {
        return scriptRepository.findById(id);
    }

    @Override
    @Transactional
    public GroovyScript save(GroovyScriptFormDTO dto) {
        validateDTO(dto);

        GroovyScript script;
        if (dto.getId() != null) {
            script = scriptRepository.findById(dto.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Script não encontrado com ID: " + dto.getId()));
        } else {
            script = new GroovyScript();
        }

        script.setName(dto.getName());
        script.setDescription(dto.getDescription());
        script.setCode(dto.getCode());
        script.setEnabled(dto.isEnabled());
        script.setPeriodicExecution(dto.isPeriodicExecution());
        script.setPeriodicitySeconds(dto.getPeriodicitySeconds());
        script.setStartDate(dto.getStartDate());
        script.setEndDate(dto.getEndDate());

        GroovyScript saved = scriptRepository.save(script);

        // Atualizar agendamento dinâmico
        if (saved.isEnabled() && saved.isPeriodicExecution()) {
            executionService.scheduleScript(saved);
        } else {
            executionService.cancelScheduledScript(saved.getId());
        }

        return saved;
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        executionService.cancelScheduledScript(id);
        scriptRepository.deleteById(id);
    }

    @Override
    @Transactional
    public GroovyScript toggleEnabled(Long id) {
        GroovyScript script = scriptRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Script não encontrado com ID: " + id));

        script.setEnabled(!script.isEnabled());
        GroovyScript saved = scriptRepository.save(script);

        if (saved.isEnabled() && saved.isPeriodicExecution()) {
            executionService.scheduleScript(saved);
        } else {
            executionService.cancelScheduledScript(saved.getId());
        }

        return saved;
    }

    @Override
    public List<ScriptExecutionLog> findLogsByScriptId(Long scriptId) {
        return logRepository.findTop20ByScriptIdOrderByExecutionTimeDesc(scriptId);
    }

    @Override
    @EventListener(ApplicationReadyEvent.class)
    public void rescheduleAllActiveScripts() {
        log.info("Inicializando reagendamento de scripts Groovy periódicos ativos...");
        List<GroovyScript> scripts = scriptRepository.findByEnabledTrueAndPeriodicExecutionTrue();
        for (GroovyScript script : scripts) {
            try {
                executionService.scheduleScript(script);
            } catch (Exception e) {
                log.error("Erro ao rearmar agendamento do script: {}", script.getName(), e);
            }
        }
        log.info("{} scripts Groovy ativos reagendados com sucesso.", scripts.size());
    }

    private void validateDTO(GroovyScriptFormDTO dto) {
        if (dto.isPeriodicExecution()) {
            if (dto.getPeriodicitySeconds() == null || dto.getPeriodicitySeconds() <= 0) {
                throw new IllegalArgumentException("A periodicidade deve ser maior que zero quando a execução periódica estiver ativada.");
            }
        }
        if (dto.getStartDate() != null && dto.getEndDate() != null) {
            if (dto.getStartDate().isAfter(dto.getEndDate()) || dto.getStartDate().isEqual(dto.getEndDate())) {
                throw new IllegalArgumentException("A data final deve ser posterior à data inicial.");
            }
        }
    }
}
