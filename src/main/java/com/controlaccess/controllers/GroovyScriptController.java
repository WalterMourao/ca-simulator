package com.controlaccess.controllers;

import com.controlaccess.dto.GroovyScriptFormDTO;
import com.controlaccess.dto.ScriptExecutionResultDTO;
import com.controlaccess.models.GroovyScript;
import com.controlaccess.models.ScriptExecutionLog;
import com.controlaccess.services.GroovyScriptExecutionService;
import com.controlaccess.services.GroovyScriptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Slf4j
@Controller
@RequestMapping("/scripts")
@RequiredArgsConstructor
public class GroovyScriptController {

    private final GroovyScriptService scriptService;
    private final GroovyScriptExecutionService executionService;

    @GetMapping
    public String listScripts(Model model) {
        model.addAttribute("scripts", scriptService.findAll());
        return "scripts/list";
    }

    @GetMapping("/new")
    public String newScriptForm(Model model) {
        GroovyScriptFormDTO dto = GroovyScriptFormDTO.builder()
                .code("// Digite seu código Groovy aqui\nprintln \"Olá do Simulador!\"\n")
                .enabled(true)
                .build();
        model.addAttribute("scriptForm", dto);
        return "scripts/form";
    }

    @GetMapping("/{id}/edit")
    public String editScriptForm(@PathVariable Long id, Model model) {
        GroovyScript script = scriptService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Script não encontrado com ID: " + id));

        GroovyScriptFormDTO dto = GroovyScriptFormDTO.builder()
                .id(script.getId())
                .name(script.getName())
                .description(script.getDescription())
                .code(script.getCode())
                .enabled(script.isEnabled())
                .periodicExecution(script.isPeriodicExecution())
                .periodicitySeconds(script.getPeriodicitySeconds())
                .startDate(script.getStartDate())
                .endDate(script.getEndDate())
                .build();

        model.addAttribute("scriptForm", dto);
        return "scripts/form";
    }

    @PostMapping
    public String saveScript(@Valid @ModelAttribute("scriptForm") GroovyScriptFormDTO form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "scripts/form";
        }

        try {
            scriptService.save(form);
            redirectAttributes.addFlashAttribute("successMessage", "Script salvo com sucesso!");
            return "redirect:/scripts";
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "scripts/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteScript(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        scriptService.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Script excluído com sucesso!");
        return "redirect:/scripts";
    }

    @PostMapping("/{id}/toggle")
    public String toggleScript(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        GroovyScript script = scriptService.toggleEnabled(id);
        String status = script.isEnabled() ? "ativado" : "desativado";
        redirectAttributes.addFlashAttribute("successMessage", "Script " + status + " com sucesso!");
        return "redirect:/scripts";
    }

    @PostMapping("/{id}/execute")
    public String executeScript(@PathVariable Long id, Model model) {
        try {
            ScriptExecutionResultDTO result = executionService.executeScript(id);
            model.addAttribute("result", result);
        } catch (Exception e) {
            ScriptExecutionResultDTO errorResult = ScriptExecutionResultDTO.builder()
                    .scriptId(id)
                    .status("FAILURE")
                    .errorMessage(e.getMessage())
                    .output("[ERRO]: " + e.getMessage())
                    .build();
            model.addAttribute("result", errorResult);
        }
        return "scripts/fragments/execution_result";
    }

    @GetMapping("/{id}/logs")
    public String viewLogs(@PathVariable Long id, Model model) {
        GroovyScript script = scriptService.findById(id).orElse(null);
        List<ScriptExecutionLog> logs = scriptService.findLogsByScriptId(id);
        model.addAttribute("script", script);
        model.addAttribute("logs", logs);
        return "scripts/fragments/logs_modal";
    }
}
