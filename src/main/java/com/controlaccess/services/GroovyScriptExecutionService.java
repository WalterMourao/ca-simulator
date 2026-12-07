package com.controlaccess.services;

import com.controlaccess.dto.ScriptExecutionResultDTO;
import com.controlaccess.models.GroovyScript;

public interface GroovyScriptExecutionService {
    ScriptExecutionResultDTO executeScript(Long scriptId);
    ScriptExecutionResultDTO executeCode(String code, String scriptName);
    void scheduleScript(GroovyScript script);
    void cancelScheduledScript(Long scriptId);
}
