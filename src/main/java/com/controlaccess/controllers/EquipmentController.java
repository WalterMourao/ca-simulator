package com.controlaccess.controllers;

import com.controlaccess.dto.EquipmentFormDTO;
import com.controlaccess.dto.EquipmentStateUpdateDTO;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentState;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.EquipmentStateService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import com.controlaccess.services.EquipmentCsvService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Controller
@RequestMapping("/equipment")
public class EquipmentController {

    private final EquipmentService equipmentService;
    private final EquipmentStateService equipmentStateService;
    private final EquipmentCsvService equipmentCsvService;
    private final com.controlaccess.repositories.controlId.UserSchemaRepository userSchemaRepository;
    private final com.controlaccess.services.controlId.ControlIdAuthorizationEventService authorizationEventService;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    public EquipmentController(EquipmentService equipmentService,
                               EquipmentStateService equipmentStateService,
                               @org.springframework.beans.factory.annotation.Autowired(required = false) EquipmentCsvService equipmentCsvService,
                               @org.springframework.beans.factory.annotation.Autowired(required = false) com.controlaccess.repositories.controlId.UserSchemaRepository userSchemaRepository,
                               @org.springframework.beans.factory.annotation.Autowired(required = false) com.controlaccess.services.controlId.ControlIdAuthorizationEventService authorizationEventService,
                               @org.springframework.beans.factory.annotation.Autowired(required = false) com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
        this.equipmentService = equipmentService;
        this.equipmentStateService = equipmentStateService;
        this.equipmentCsvService = equipmentCsvService;
        this.userSchemaRepository = userSchemaRepository;
        this.authorizationEventService = authorizationEventService;
        this.objectMapper = objectMapper != null ? objectMapper : new com.fasterxml.jackson.databind.ObjectMapper();
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("equipments", equipmentService.findAllActive());
        return "equipment/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("equipment", new EquipmentFormDTO());
        model.addAttribute("types", EquipmentType.values());
        model.addAttribute("brands", EquipmentBrand.values());
        return "equipment/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("equipment") EquipmentFormDTO formDTO, BindingResult result, Model model) {
        if (result.hasErrors()) {
            model.addAttribute("types", EquipmentType.values());
            model.addAttribute("brands", EquipmentBrand.values());
            return "equipment/form";
        }
        try {
            if (formDTO.getId() != null) {
                Equipment existing = equipmentService.findById(formDTO.getId());
                Equipment toUpdate = formDTO.toEntity(existing.getConfiguration());
                equipmentService.updateEquipment(formDTO.getId(), toUpdate);
            } else {
                Equipment toSave = formDTO.toEntity(null);
                equipmentService.saveEquipment(toSave);
            }
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("types", EquipmentType.values());
            model.addAttribute("brands", EquipmentBrand.values());
            return "equipment/form";
        }
        return "redirect:/equipment";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Equipment entity = equipmentService.findById(id);
        model.addAttribute("equipment", EquipmentFormDTO.fromEntity(entity));
        model.addAttribute("types", EquipmentType.values());
        model.addAttribute("brands", EquipmentBrand.values());
        return "equipment/form";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        equipmentService.softDelete(id);
        return "redirect:/equipment";
    }

    @GetMapping("/{id}/state")
    public String viewState(@PathVariable Long id, Model model) {
        Equipment entity = equipmentService.findById(id);
        if (entity == null) {
            return "redirect:/equipment";
        }
        EquipmentState state = equipmentStateService.getState(id);
        model.addAttribute("equipment", entity);
        model.addAttribute("state", state);
        return "fragments/equipment_state_modal :: stateModal";
    }

    @PostMapping("/{id}/state")
    public String updateState(@PathVariable Long id,
                              @ModelAttribute EquipmentStateUpdateDTO updateDTO,
                              Model model) {
        Equipment entity = equipmentService.findById(id);
        if (entity == null) {
            return "redirect:/equipment";
        }
        equipmentStateService.updateState(id, updateDTO);
        EquipmentState state = equipmentStateService.getState(id);
        model.addAttribute("equipment", entity);
        model.addAttribute("state", state);
        return "fragments/equipment_state_modal :: stateContent";
    }

    @GetMapping("/{id}/remote-auth")
    public String viewRemoteAuthModal(@PathVariable Long id, Model model) {
        Equipment entity = equipmentService.findById(id);
        if (entity == null) {
            return "redirect:/equipment";
        }
        model.addAttribute("equipment", entity);
        return "fragments/controlid_remote_auth_modal :: remoteAuthModal";
    }

    @GetMapping("/{id}/users/autocomplete")
    public String autocompleteUsers(@PathVariable Long id,
                                    @RequestParam(value = "userName", required = false) String userName,
                                    @RequestParam(value = "query", required = false) String queryParam,
                                    Model model) {
        Equipment entity = equipmentService.findById(id);
        if (entity == null || !EquipmentBrand.CONTROL_ID.equals(entity.getBrand())) {
            model.addAttribute("suggestions", java.util.List.of());
            return "fragments/controlid_remote_auth_modal :: autocompleteList";
        }
        String q = (userName != null && !userName.trim().isEmpty()) ? userName : queryParam;
        if (q == null || q.trim().isEmpty()) {
            model.addAttribute("suggestions", java.util.List.of());
        } else {
            var users = userSchemaRepository.searchByNameLike(entity, q.trim(), 10);
            var suggestions = users.stream()
                    .map(u -> new com.controlaccess.dto.controlid.ControlIdUserSuggestionDTO(u.getId(), u.getName(), u.getDocument()))
                    .toList();
            model.addAttribute("suggestions", suggestions);
        }
        return "fragments/controlid_remote_auth_modal :: autocompleteList";
    }

    @PostMapping("/{id}/remote-auth")
    public String triggerRemoteAuthManual(@PathVariable Long id,
                                          @ModelAttribute com.controlaccess.dto.controlid.ControlIdRemoteAuthManualRequestDTO requestDTO,
                                          Model model) {
        Equipment entity = equipmentService.findById(id);
        if (entity == null) {
            model.addAttribute("errorMessage", "Equipamento não encontrado.");
            return "fragments/controlid_remote_auth_modal :: feedbackError";
        }

        try {
            String mode = requestDTO.getMode() != null ? requestDTO.getMode().toUpperCase().trim() : "JSON";
            switch (mode) {
                case "USER_NAME":
                    if (requestDTO.getUserName() == null || requestDTO.getUserName().trim().isEmpty()) {
                        throw new IllegalArgumentException("Nome do usuário é obrigatório.");
                    }
                    authorizationEventService.triggerAuthorizationByUserName(id, requestDTO.getUserName().trim());
                    model.addAttribute("message", "Autorização remota disparada com sucesso para o usuário: " + requestDTO.getUserName().trim());
                    break;

                case "USER_ID":
                    if (requestDTO.getUserId() == null) {
                        throw new IllegalArgumentException("ID do usuário é obrigatório.");
                    }
                    authorizationEventService.triggerAuthorizationByUserId(id, requestDTO.getUserId());
                    model.addAttribute("message", "Autorização remota disparada com sucesso para o usuário ID: " + requestDTO.getUserId());
                    break;

                case "JSON":
                default:
                    if (requestDTO.getJsonPayload() == null || requestDTO.getJsonPayload().trim().isEmpty()) {
                        throw new IllegalArgumentException("Payload JSON é obrigatório.");
                    }
                    com.controlaccess.dto.controlid.ControlIdRemoteUserAuthorizationDTO dto =
                            objectMapper.readValue(requestDTO.getJsonPayload(), com.controlaccess.dto.controlid.ControlIdRemoteUserAuthorizationDTO.class);
                    authorizationEventService.triggerAuthorization(id, dto);
                    model.addAttribute("message", "Autorização remota disparada com sucesso via JSON.");
                    break;
            }
            return "fragments/controlid_remote_auth_modal :: feedbackSuccess";
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "fragments/controlid_remote_auth_modal :: feedbackError";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Falha ao processar disparo: " + e.getMessage());
            return "fragments/controlid_remote_auth_modal :: feedbackError";
        }
    }

    @GetMapping("/export")
    public void exportEquipments(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"equipments.csv\"");
        if (equipmentCsvService != null) {
            equipmentCsvService.exportEquipmentsToCsv(response.getOutputStream());
        }
    }

    @GetMapping("/import-modal")
    public String importModal() {
        return "fragments/equipment_import_modal";
    }

    @PostMapping("/import")
    public String importEquipments(@RequestParam("file") MultipartFile file, RedirectAttributes redirectAttributes) {
        if (file == null || file.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Nenhum arquivo enviado ou o arquivo está vazio.");
            return "redirect:/equipment";
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.toLowerCase().endsWith(".csv")) {
            redirectAttributes.addFlashAttribute("errorMessage", "Apenas arquivos com formato .csv são permitidos.");
            return "redirect:/equipment";
        }

        try {
            com.controlaccess.dto.EquipmentImportSummary summary = equipmentCsvService.importEquipmentsFromCsv(file.getInputStream());
            if (summary.getSuccessCount() > 0) {
                redirectAttributes.addFlashAttribute("successMessage",
                        String.format("Importação concluída com sucesso: %d equipamento(s) cadastrado(s).", summary.getSuccessCount()));
            }
            if (summary.getErrorCount() > 0) {
                redirectAttributes.addFlashAttribute("importErrors", summary.getErrors());
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Erro ao processar importação: " + e.getMessage());
        }

        return "redirect:/equipment";
    }
}
