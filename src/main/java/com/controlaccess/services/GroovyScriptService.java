package com.controlaccess.services;

import com.controlaccess.dto.GroovyScriptFormDTO;
import com.controlaccess.models.GroovyScript;
import com.controlaccess.models.ScriptExecutionLog;

import java.util.List;
import java.util.Optional;

public interface GroovyScriptService {
    List<GroovyScript> findAll();
    Optional<GroovyScript> findById(Long id);
    GroovyScript save(GroovyScriptFormDTO dto);
    void deleteById(Long id);
    GroovyScript toggleEnabled(Long id);
    List<ScriptExecutionLog> findLogsByScriptId(Long scriptId);
    void rescheduleAllActiveScripts();
}
