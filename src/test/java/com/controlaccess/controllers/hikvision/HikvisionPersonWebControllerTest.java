package com.controlaccess.controllers.hikvision;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.models.hikvision.HikvisionPerson;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionPersonRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class HikvisionPersonWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private HikvisionPersonRepository personRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Equipment hikEquipment;

    @BeforeEach
    void setUp() {
        personRepository.deleteAll();

        List<Equipment> existing = equipmentRepository.findAll();
        for (Equipment e : existing) {
            if (EquipmentBrand.HIKVISION.equals(e.getBrand())) {
                hikEquipment = e;
                break;
            }
        }

        if (hikEquipment == null) {
            hikEquipment = new Equipment();
            hikEquipment.setName("Hikvision Turnstile Web");
            hikEquipment.setType(EquipmentType.TURNSTILE);
            hikEquipment.setBrand(EquipmentBrand.HIKVISION);
            hikEquipment.setPort(9096);
            hikEquipment.setConfiguration("{\"username\":\"admin\",\"password\":\"admin12345\"}");
            hikEquipment = equipmentRepository.save(hikEquipment);
        }
    }

    @Test
    @DisplayName("GET /hikvision/persons - Renders index view")
    void testIndex() throws Exception {
        mockMvc.perform(get("/hikvision/persons"))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-persons/index"))
                .andExpect(content().string(containsString("Gestão de Pessoas (Hikvision)")));
    }

    @Test
    @DisplayName("GET /hikvision/persons/items - Renders person table fragment")
    void testGetItems() throws Exception {
        HikvisionPerson p = HikvisionPerson.builder()
                .equipment(hikEquipment)
                .employeeNo("2001")
                .document("2001")
                .name("Joao da Silva")
                .userType("normal")
                .build();
        personRepository.save(p);

        mockMvc.perform(get("/hikvision/persons/items?equipmentId=" + hikEquipment.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-persons/fragments/person_list :: list"))
                .andExpect(content().string(containsString("2001")))
                .andExpect(content().string(containsString("Joao da Silva")));
    }

    @Test
    @DisplayName("POST /hikvision/persons/save - Creates and updates person")
    void testSaveAndUpdatePerson() throws Exception {
        Map<String, Object> payload = Map.of(
                "employeeNo", "3001",
                "name", "Mariana Web",
                "userType", "visitor",
                "doorRight", "1,2"
        );

        // Save
        mockMvc.perform(post("/hikvision/persons/save?equipmentId=" + hikEquipment.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        HikvisionPerson saved = personRepository.findByEquipmentIdAndEmployeeNo(hikEquipment.getId(), "3001").orElseThrow();

        // Update
        Map<String, Object> updatePayload = Map.of(
                "employeeNo", "3001",
                "name", "Mariana Web Silva",
                "userType", "normal"
        );

        mockMvc.perform(post("/hikvision/persons/save?equipmentId=" + hikEquipment.getId() + "&id=" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Delete
        mockMvc.perform(delete("/hikvision/persons/delete?id=" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("US4: Gestão de cartões vinculados à pessoa via endpoints Web/HTMX")
    void testPersonCardsWebOperations() throws Exception {
        HikvisionPerson person = HikvisionPerson.builder()
                .employeeNo("4001")
                .document("4001")
                .name("Roberto Cartões")
                .userType("normal")
                .equipment(hikEquipment)
                .build();
        person = personRepository.save(person);

        // 1. Obter fragmento de cartões (inicialmente vazio)
        mockMvc.perform(get("/hikvision/persons/" + person.getId() + "/cards"))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-persons/fragments/person_cards_modal :: cards_table"))
                .andExpect(content().string(containsString("Nenhum cartão vinculado")));

        // 2. Adicionar cartão à pessoa
        Map<String, String> addCardPayload = Map.of(
                "cardNo", "CARD-WEB-888",
                "cardType", "patrolCard"
        );
        mockMvc.perform(post("/hikvision/persons/" + person.getId() + "/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(addCardPayload)))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-persons/fragments/person_cards_modal :: cards_table"))
                .andExpect(content().string(containsString("CARD-WEB-888")))
                .andExpect(content().string(containsString("patrolCard")));

        // 3. Obter lista de pessoas e verificar exibição do cartão/contador na tabela
        mockMvc.perform(get("/hikvision/persons/items?equipmentId=" + hikEquipment.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("cartão(ões)")));

        // 4. Testar cascade: ao excluir a pessoa, o cartão é removido em cascata
        mockMvc.perform(delete("/hikvision/persons/delete?id=" + person.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        org.junit.jupiter.api.Assertions.assertFalse(personRepository.existsById(person.getId()));
    }

    @Test
    @DisplayName("US4: Gestão de face vinculada à pessoa via endpoints Web/HTMX")
    void testPersonFaceWebOperations() throws Exception {
        HikvisionPerson person = HikvisionPerson.builder()
                .employeeNo("5001")
                .document("5001")
                .name("Camila Faces")
                .userType("normal")
                .equipment(hikEquipment)
                .build();
        person = personRepository.save(person);

        // 1. Obter fragmento de face (inicialmente sem face)
        mockMvc.perform(get("/hikvision/persons/" + person.getId() + "/face"))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-persons/fragments/person_face_modal :: face_content"))
                .andExpect(content().string(containsString("Nenhuma biometria facial cadastrada")));

        // 2. Fazer upload de foto facial
        org.springframework.mock.web.MockMultipartFile faceFile = new org.springframework.mock.web.MockMultipartFile(
                "faceImage", "foto.jpg", "image/jpeg", "JPEG_DATA_WEB".getBytes());

        mockMvc.perform(multipart("/hikvision/persons/" + person.getId() + "/face")
                        .file(faceFile))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-persons/fragments/person_face_modal :: face_content"))
                .andExpect(content().string(containsString("Remover Foto Facial")));

        // 3. Obter bytes da foto facial via GET endpoint
        mockMvc.perform(get("/hikvision/persons/" + person.getId() + "/face/image"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes("JPEG_DATA_WEB".getBytes()));

        // 4. Obter lista de pessoas e verificar badge 'Cadastrada'
        mockMvc.perform(get("/hikvision/persons/items?equipmentId=" + hikEquipment.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cadastrada")));

        // 5. Excluir biometria facial
        mockMvc.perform(delete("/hikvision/persons/" + person.getId() + "/face"))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-persons/fragments/person_face_modal :: face_content"))
                .andExpect(content().string(containsString("Nenhuma biometria facial cadastrada")));
    }

    @Test
    @DisplayName("US4 - Deve gerenciar biometrias digitais da pessoa via modal web")
    void testPersonFingerprintWebCrud() throws Exception {
        HikvisionPerson person = HikvisionPerson.builder()
                .employeeNo("6001")
                .document("6001")
                .name("Marcos Digitais")
                .userType("normal")
                .equipment(hikEquipment)
                .build();
        person = personRepository.save(person);

        // 1. Obter fragmento de digitais (inicialmente sem digitais)
        mockMvc.perform(get("/hikvision/persons/" + person.getId() + "/fingerprints"))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-persons/fragments/person_fingerprint_modal :: fingerprint_content"))
                .andExpect(content().string(containsString("Nenhuma digital cadastrada")));

        // 2. Adicionar digital via POST
        mockMvc.perform(post("/hikvision/persons/" + person.getId() + "/fingerprints")
                        .param("fingerPrintID", "1")
                        .param("fingerType", "normalFP")
                        .param("fingerData", "MOCK_BASE64_TEMPLATE"))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-persons/fragments/person_fingerprint_modal :: fingerprint_content"))
                .andExpect(content().string(containsString("Dedo 1")))
                .andExpect(content().string(containsString("normalFP")));

        // 3. Obter lista de pessoas e verificar badge '1 digital(is)'
        mockMvc.perform(get("/hikvision/persons/items?equipmentId=" + hikEquipment.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("digital(is)")));

        // 4. Excluir digital
        mockMvc.perform(delete("/hikvision/persons/" + person.getId() + "/fingerprints/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("hikvision-persons/fragments/person_fingerprint_modal :: fingerprint_content"))
                .andExpect(content().string(containsString("Nenhuma digital cadastrada")));
    }
}

