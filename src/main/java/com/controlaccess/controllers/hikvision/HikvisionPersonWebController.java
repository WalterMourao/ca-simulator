package com.controlaccess.controllers.hikvision;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.hikvision.HikvisionPerson;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionPersonRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/hikvision/persons")
public class HikvisionPersonWebController {

    private final EquipmentRepository equipmentRepository;
    private final HikvisionPersonRepository personRepository;
    private final com.controlaccess.repositories.hikvision.HikvisionCardRepository cardRepository;
    private final com.controlaccess.repositories.hikvision.HikvisionFaceRepository faceRepository;
    private final com.controlaccess.services.hikvision.HikvisionFaceService faceService;
    private final com.controlaccess.services.hikvision.HikvisionFingerprintService fingerprintService;

    public HikvisionPersonWebController(EquipmentRepository equipmentRepository,
                                        HikvisionPersonRepository personRepository,
                                        com.controlaccess.repositories.hikvision.HikvisionCardRepository cardRepository,
                                        com.controlaccess.repositories.hikvision.HikvisionFaceRepository faceRepository,
                                        com.controlaccess.services.hikvision.HikvisionFaceService faceService,
                                        com.controlaccess.services.hikvision.HikvisionFingerprintService fingerprintService) {
        this.equipmentRepository = equipmentRepository;
        this.personRepository = personRepository;
        this.cardRepository = cardRepository;
        this.faceRepository = faceRepository;
        this.faceService = faceService;
        this.fingerprintService = fingerprintService;
    }

    @GetMapping
    public String index(Model model, @RequestParam(value = "equipmentId", required = false) Long equipmentId) {
        List<Equipment> hikEquipments = equipmentRepository.findByBrandAndActiveTrue(EquipmentBrand.HIKVISION);
        model.addAttribute("equipments", hikEquipments);
        model.addAttribute("selectedEquipmentId", equipmentId);

        if (equipmentId != null) {
            List<HikvisionPerson> persons = personRepository.findByEquipmentIdOrderByEmployeeNoAsc(equipmentId);
            model.addAttribute("persons", persons);
        }

        return "hikvision-persons/index";
    }

    @GetMapping("/items")
    public String getItems(@RequestParam("equipmentId") Long equipmentId, Model model) {
        List<HikvisionPerson> persons = personRepository.findByEquipmentIdOrderByEmployeeNoAsc(equipmentId);
        model.addAttribute("persons", persons);
        model.addAttribute("selectedEquipmentId", equipmentId);
        return "hikvision-persons/fragments/person_list :: list";
    }

    @PostMapping("/save")
    @ResponseBody
    public ResponseEntity<?> savePerson(@RequestParam("equipmentId") Long equipmentId,
                                        @RequestParam(value = "id", required = false) Long id,
                                        @RequestBody Map<String, Object> payload) {
        Equipment equipment = equipmentRepository.findById(equipmentId).orElse(null);
        if (equipment == null || !EquipmentBrand.HIKVISION.equals(equipment.getBrand())) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "Equipamento inválido ou não Hikvision"));
        }

        String employeeNo = (String) payload.get("employeeNo");
        String name = (String) payload.get("name");

        if (employeeNo == null || employeeNo.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "Matrícula (employeeNo) é obrigatória"));
        }
        if (name == null || name.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "Nome é obrigatório"));
        }

        HikvisionPerson person;
        if (id != null) {
            person = personRepository.findById(id).orElse(null);
            if (person == null) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "error", "Pessoa não encontrada para edição"));
            }
        } else {
            // Check uniqueness for this equipment
            Optional<HikvisionPerson> existing = personRepository.findByEquipmentIdAndEmployeeNo(equipmentId, employeeNo.trim());
            if (existing.isPresent()) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "error", "Já existe pessoa com esta matrícula no equipamento"));
            }
            person = new HikvisionPerson();
            person.setEquipment(equipment);
        }

        person.setEmployeeNo(employeeNo.trim());
        person.setDocument(employeeNo.trim());
        person.setName(name.trim());
        person.setUserType(payload.get("userType") != null ? (String) payload.get("userType") : "normal");
        person.setDoorRight(payload.get("doorRight") != null ? (String) payload.get("doorRight") : "1");
        person.setPassword((String) payload.get("password"));
        person.setGender((String) payload.get("gender"));
        person.setValidBeginTime((String) payload.get("validBeginTime"));
        person.setValidEndTime((String) payload.get("validEndTime"));
        person.setTimeType(payload.get("timeType") != null ? (String) payload.get("timeType") : "local");
        person.setEnableValid(payload.get("enableValid") != null ? Boolean.valueOf(payload.get("enableValid").toString()) : true);
        person.setLocalUiRight(payload.get("localUiRight") != null ? Boolean.valueOf(payload.get("localUiRight").toString()) : true);

        personRepository.save(person);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @DeleteMapping("/delete")
    @ResponseBody
    public ResponseEntity<?> deletePerson(@RequestParam("id") Long id) {
        if (!personRepository.existsById(id)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "Pessoa não encontrada"));
        }
        personRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @GetMapping("/{personId}/cards")
    public String getPersonCards(@PathVariable("personId") Long personId, Model model) {
        List<com.controlaccess.models.hikvision.HikvisionCard> cards = cardRepository.findByPersonIdOrderByCardNoAsc(personId);
        model.addAttribute("cards", cards);
        return "hikvision-persons/fragments/person_cards_modal :: cards_table";
    }

    @PostMapping("/{personId}/cards")
    public String addPersonCard(@PathVariable("personId") Long personId,
                                @RequestBody Map<String, String> payload,
                                Model model) {
        HikvisionPerson person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Pessoa não encontrada"));

        String cardNo = payload.get("cardNo");
        String cardType = payload.get("cardType");

        if (cardNo == null || cardNo.trim().isEmpty()) {
            throw new IllegalArgumentException("Número do cartão é obrigatório");
        }

        if (cardRepository.existsByEquipmentIdAndCardNo(person.getEquipment().getId(), cardNo.trim())) {
            throw new IllegalArgumentException("Já existe cartão com este número no equipamento");
        }

        com.controlaccess.models.hikvision.HikvisionCard card = com.controlaccess.models.hikvision.HikvisionCard.builder()
                .cardNo(cardNo.trim())
                .cardType(cardType != null && !cardType.trim().isEmpty() ? cardType.trim() : "normalCard")
                .person(person)
                .equipment(person.getEquipment())
                .build();

        cardRepository.save(card);

        List<com.controlaccess.models.hikvision.HikvisionCard> cards = cardRepository.findByPersonIdOrderByCardNoAsc(personId);
        model.addAttribute("cards", cards);
        return "hikvision-persons/fragments/person_cards_modal :: cards_table";
    }

    @DeleteMapping("/cards/{cardId}")
    public String deletePersonCard(@PathVariable("cardId") Long cardId, Model model) {
        com.controlaccess.models.hikvision.HikvisionCard card = cardRepository.findById(cardId)
                .orElseThrow(() -> new IllegalArgumentException("Cartão não encontrado"));
        Long personId = card.getPerson().getId();
        cardRepository.delete(card);

        List<com.controlaccess.models.hikvision.HikvisionCard> cards = cardRepository.findByPersonIdOrderByCardNoAsc(personId);
        model.addAttribute("cards", cards);
        return "hikvision-persons/fragments/person_cards_modal :: cards_table";
    }

    // --- Face Management Endpoints ---

    @GetMapping("/{personId}/face")
    public String getPersonFace(@PathVariable("personId") Long personId, Model model) {
        HikvisionPerson person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Pessoa não encontrada"));
        List<com.controlaccess.models.hikvision.HikvisionFace> faces = faceRepository.findByPersonIdOrderByCreatedAtDesc(personId);
        model.addAttribute("person", person);
        model.addAttribute("face", faces.isEmpty() ? null : faces.get(0));
        return "hikvision-persons/fragments/person_face_modal :: face_content";
    }

    @PostMapping("/{personId}/face")
    public String uploadPersonFace(@PathVariable("personId") Long personId,
                                  @RequestParam("faceImage") org.springframework.web.multipart.MultipartFile faceImage,
                                  Model model) {
        HikvisionPerson person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Pessoa não encontrada"));

        if (faceImage == null || faceImage.isEmpty()) {
            throw new IllegalArgumentException("Arquivo de imagem é obrigatório");
        }

        try {
            faceService.savePersonFace(person.getEquipment().getId(), personId, faceImage.getBytes());
        } catch (java.io.IOException e) {
            throw new IllegalArgumentException("Falha ao ler os bytes da imagem");
        }

        List<com.controlaccess.models.hikvision.HikvisionFace> faces = faceRepository.findByPersonIdOrderByCreatedAtDesc(personId);
        model.addAttribute("person", person);
        model.addAttribute("face", faces.isEmpty() ? null : faces.get(0));
        return "hikvision-persons/fragments/person_face_modal :: face_content";
    }

    @DeleteMapping("/{personId}/face")
    public String deletePersonFace(@PathVariable("personId") Long personId, Model model) {
        HikvisionPerson person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Pessoa não encontrada"));

        faceService.deletePersonFace(personId);

        model.addAttribute("person", person);
        model.addAttribute("face", null);
        return "hikvision-persons/fragments/person_face_modal :: face_content";
    }

    @GetMapping("/{personId}/face/image")
    @ResponseBody
    public ResponseEntity<byte[]> getPersonFaceImage(@PathVariable("personId") Long personId) {
        byte[] imageBytes = faceService.getFaceImageBytesByPersonId(personId);
        if (imageBytes == null || imageBytes.length == 0) {
            return ResponseEntity.notFound().build();
        }
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.IMAGE_JPEG);
        return new ResponseEntity<>(imageBytes, headers, org.springframework.http.HttpStatus.OK);
    }

    // --- Fingerprint Management Endpoints ---

    @GetMapping("/{personId}/fingerprints")
    public String getPersonFingerprints(@PathVariable("personId") Long personId, Model model) {
        HikvisionPerson person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Pessoa não encontrada"));
        List<com.controlaccess.models.hikvision.HikvisionFingerprint> fingerprints = fingerprintService.getFingerprintsByPerson(personId);
        model.addAttribute("person", person);
        model.addAttribute("fingerprints", fingerprints);
        return "hikvision-persons/fragments/person_fingerprint_modal :: fingerprint_content";
    }

    @PostMapping("/{personId}/fingerprints")
    public String addPersonFingerprint(@PathVariable("personId") Long personId,
                                      @RequestParam("fingerPrintID") Integer fingerPrintID,
                                      @RequestParam(value = "fingerType", required = false, defaultValue = "normalFP") String fingerType,
                                      @RequestParam("fingerData") String fingerData,
                                      Model model) {
        HikvisionPerson person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Pessoa não encontrada"));

        fingerprintService.addFingerprintForPerson(personId, fingerPrintID, fingerType, fingerData);

        List<com.controlaccess.models.hikvision.HikvisionFingerprint> fingerprints = fingerprintService.getFingerprintsByPerson(personId);
        model.addAttribute("person", person);
        model.addAttribute("fingerprints", fingerprints);
        return "hikvision-persons/fragments/person_fingerprint_modal :: fingerprint_content";
    }

    @DeleteMapping("/{personId}/fingerprints/{fingerPrintID}")
    public String deletePersonFingerprint(@PathVariable("personId") Long personId,
                                         @PathVariable("fingerPrintID") Integer fingerPrintID,
                                         Model model) {
        HikvisionPerson person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Pessoa não encontrada"));

        fingerprintService.deleteFingerprintForPerson(personId, fingerPrintID);

        List<com.controlaccess.models.hikvision.HikvisionFingerprint> fingerprints = fingerprintService.getFingerprintsByPerson(personId);
        model.addAttribute("person", person);
        model.addAttribute("fingerprints", fingerprints);
        return "hikvision-persons/fragments/person_fingerprint_modal :: fingerprint_content";
    }
}
