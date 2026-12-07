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
        return "settings";
    }

    @PostMapping
    public String saveSettings(@RequestParam(value = "maxThreads", required = false) String maxThreadsStr, Model model) {
        try {
            if (maxThreadsStr == null || maxThreadsStr.trim().isEmpty()) {
                throw new NumberFormatException();
            }
            int maxThreads = Integer.parseInt(maxThreadsStr);
            if (maxThreads <= 0) {
                throw new IllegalArgumentException("O valor deve ser maior que zero.");
            }
            settingsService.setMaxThreads(maxThreads);
            model.addAttribute("successMessage", "Configuração salva com sucesso.");
            model.addAttribute("maxThreads", maxThreads);
        } catch (NumberFormatException e) {
            model.addAttribute("errorMessage", "Valor inválido para maxThreads.");
            model.addAttribute("maxThreads", settingsService.getMaxThreads());
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("maxThreads", settingsService.getMaxThreads());
        }
        return "settings";
    }
}
