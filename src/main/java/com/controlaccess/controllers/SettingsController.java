package com.controlaccess.controllers;

import com.controlaccess.services.SettingsService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/settings")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public String getSettings(Model model) {
        model.addAttribute("maxThreads", settingsService.getMaxThreads());
        model.addAttribute("logRetentionDays", settingsService.getLogRetentionDays());
        return "settings";
    }

    @PostMapping
    public String saveSettings(
            @RequestParam(value = "maxThreads", required = false) String maxThreadsStr,
            @RequestParam(value = "logRetentionDays", required = false) String logRetentionDaysStr,
            Model model) {
        try {
            int maxThreads = parsePositiveInt(
                    maxThreadsStr,
                    "Valor inválido para maxThreads.",
                    "O valor deve ser maior que zero.");
            int logRetentionDays = parsePositiveInt(
                    logRetentionDaysStr,
                    "Valor inválido para retenção de logs.",
                    "O período de retenção de logs deve ser maior que zero.");

            settingsService.setMaxThreads(maxThreads);
            settingsService.setLogRetentionDays(logRetentionDays);

            model.addAttribute("successMessage", "Configuração salva com sucesso.");
            model.addAttribute("maxThreads", maxThreads);
            model.addAttribute("logRetentionDays", logRetentionDays);
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("maxThreads", settingsService.getMaxThreads());
            model.addAttribute("logRetentionDays", settingsService.getLogRetentionDays());
        }
        return "settings";
    }

    private int parsePositiveInt(String rawValue, String invalidMessage, String nonPositiveMessage) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            throw new IllegalArgumentException(invalidMessage);
        }
        int parsed;
        try {
            parsed = Integer.parseInt(rawValue.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(invalidMessage);
        }
        if (parsed <= 0) {
            throw new IllegalArgumentException(nonPositiveMessage);
        }
        return parsed;
    }
}
