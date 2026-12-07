package com.controlaccess.services.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.hikvision.HikvisionFingerprint;
import com.controlaccess.models.hikvision.HikvisionPerson;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionFingerprintRepository;
import com.controlaccess.repositories.hikvision.HikvisionPersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class HikvisionFingerprintService {

    private final EquipmentRepository equipmentRepository;
    private final HikvisionPersonRepository personRepository;
    private final HikvisionFingerprintRepository fingerprintRepository;

    public HikvisionFingerprintService(EquipmentRepository equipmentRepository,
                                     HikvisionPersonRepository personRepository,
                                     HikvisionFingerprintRepository fingerprintRepository) {
        this.equipmentRepository = equipmentRepository;
        this.personRepository = personRepository;
        this.fingerprintRepository = fingerprintRepository;
    }

    private Equipment validateAndGetEquipment(Long equipmentId) {
        return equipmentRepository.findById(equipmentId)
                .filter(eq -> EquipmentBrand.HIKVISION.equals(eq.getBrand()))
                .orElseThrow(() -> new IllegalArgumentException("Equipment not found or not Hikvision"));
    }

    @Transactional
    public HikvisionResponseStatusDTO downloadFingerprint(Long equipmentId, HikvisionFingerPrintCfgDTO request) {
        if (request == null || request.getFingerPrintCfg() == null) {
            return HikvisionResponseStatusDTO.badParameters("No fingerprint config provided");
        }
        HikvisionFingerPrintCfgDTO.FingerPrintCfgData cfg = request.getFingerPrintCfg();
        String employeeNo = cfg.getEmployeeNo();
        Integer fingerPrintID = cfg.getFingerPrintID();
        String fingerData = cfg.getFingerData();

        if (employeeNo == null || employeeNo.trim().isEmpty()) {
            return HikvisionResponseStatusDTO.badParameters("employeeNo is required");
        }
        if (fingerPrintID == null || fingerPrintID < 1 || fingerPrintID > 10) {
            return HikvisionResponseStatusDTO.badParameters("fingerPrintID must be between 1 and 10");
        }
        if (fingerData == null || fingerData.trim().isEmpty()) {
            return HikvisionResponseStatusDTO.badParameters("fingerData is required");
        }

        Equipment equipment = validateAndGetEquipment(equipmentId);

        HikvisionPerson person = personRepository.findByEquipmentIdAndEmployeeNo(equipmentId, employeeNo.trim())
                .orElse(null);
        if (person == null) {
            return HikvisionResponseStatusDTO.builder()
                    .statusCode(4)
                    .statusString("Invalid Operation")
                    .subStatusCode("employeeNoNotExist")
                    .errorCode(1073807361)
                    .errorMsg("Employee No does not exist")
                    .build();
        }

        Optional<HikvisionFingerprint> existingOpt = fingerprintRepository.findByEquipmentAndPersonAndFingerPrintID(equipment, person, fingerPrintID);
        HikvisionFingerprint fingerprint;
        if (existingOpt.isPresent()) {
            fingerprint = existingOpt.get();
            fingerprint.setFingerData(fingerData.trim());
            fingerprint.setFingerType(cfg.getFingerType() != null && !cfg.getFingerType().trim().isEmpty() ? cfg.getFingerType().trim() : "normalFP");
            if (cfg.getLeaderFP() != null && !cfg.getLeaderFP().isEmpty()) {
                fingerprint.setLeaderFP(cfg.getLeaderFP().stream().map(String::valueOf).collect(Collectors.joining(",")));
            }
        } else {
            String leaderFpStr = (cfg.getLeaderFP() != null && !cfg.getLeaderFP().isEmpty())
                    ? cfg.getLeaderFP().stream().map(String::valueOf).collect(Collectors.joining(","))
                    : null;
            fingerprint = HikvisionFingerprint.builder()
                    .equipment(equipment)
                    .person(person)
                    .fingerPrintID(fingerPrintID)
                    .fingerType(cfg.getFingerType() != null && !cfg.getFingerType().trim().isEmpty() ? cfg.getFingerType().trim() : "normalFP")
                    .fingerData(fingerData.trim())
                    .cardReaderNo(1)
                    .leaderFP(leaderFpStr)
                    .build();
        }

        fingerprintRepository.save(fingerprint);
        return HikvisionResponseStatusDTO.ok();
    }

    public HikvisionFingerPrintStatusDTO getFingerprintProgress(Long equipmentId) {
        validateAndGetEquipment(equipmentId);
        return HikvisionFingerPrintStatusDTO.builder()
                .fingerPrintStatus(HikvisionFingerPrintStatusDTO.FingerPrintStatusData.builder()
                        .totalStatus(1)
                        .statusList(List.of(
                                HikvisionFingerPrintStatusDTO.CardReaderStatus.builder()
                                        .cardReaderRecvStatus(1)
                                        .errorMsg("")
                                        .build()
                        ))
                        .build())
                .build();
    }

    @Transactional
    public HikvisionResponseStatusDTO modifyFingerprint(Long equipmentId, HikvisionFingerPrintModifyDTO request) {
        if (request == null || request.getFingerPrintModify() == null) {
            return HikvisionResponseStatusDTO.badParameters("No fingerprint modify data provided");
        }
        HikvisionFingerPrintModifyDTO.FingerPrintModifyData data = request.getFingerPrintModify();
        String employeeNo = data.getEmployeeNo();
        Integer fingerPrintID = data.getFingerPrintID();

        if (employeeNo == null || employeeNo.trim().isEmpty()) {
            return HikvisionResponseStatusDTO.badParameters("employeeNo is required");
        }
        if (fingerPrintID == null || fingerPrintID < 1 || fingerPrintID > 10) {
            return HikvisionResponseStatusDTO.badParameters("fingerPrintID must be between 1 and 10");
        }

        Equipment equipment = validateAndGetEquipment(equipmentId);
        HikvisionPerson person = personRepository.findByEquipmentIdAndEmployeeNo(equipmentId, employeeNo.trim())
                .orElse(null);
        if (person == null) {
            return HikvisionResponseStatusDTO.builder()
                    .statusCode(4)
                    .statusString("Invalid Operation")
                    .subStatusCode("employeeNoNotExist")
                    .errorCode(1073807361)
                    .errorMsg("Employee No does not exist")
                    .build();
        }

        HikvisionFingerprint fingerprint = fingerprintRepository.findByEquipmentAndPersonAndFingerPrintID(equipment, person, fingerPrintID)
                .orElse(null);
        if (fingerprint == null) {
            return HikvisionResponseStatusDTO.builder()
                    .statusCode(4)
                    .statusString("Invalid Operation")
                    .subStatusCode("fingerprintNotExist")
                    .errorMsg("Fingerprint does not exist")
                    .build();
        }

        if (data.getFingerType() != null && !data.getFingerType().trim().isEmpty()) {
            fingerprint.setFingerType(data.getFingerType().trim());
        }
        if (data.getCardReaderNo() != null) {
            fingerprint.setCardReaderNo(data.getCardReaderNo());
        }
        if (data.getLeaderFP() != null) {
            fingerprint.setLeaderFP(data.getLeaderFP().stream().map(String::valueOf).collect(Collectors.joining(",")));
        }

        fingerprintRepository.save(fingerprint);
        return HikvisionResponseStatusDTO.ok();
    }

    @Transactional(readOnly = true)
    public HikvisionFingerPrintInfoDTO uploadFingerprints(Long equipmentId, HikvisionFingerPrintCondDTO cond) {
        validateAndGetEquipment(equipmentId);
        if (cond == null || cond.getFingerPrintCond() == null) {
            return HikvisionFingerPrintInfoDTO.builder()
                    .fingerPrintInfo(HikvisionFingerPrintInfoDTO.FingerPrintInfoData.builder()
                            .searchID("")
                            .status("NoFP")
                            .fingerPrintList(Collections.emptyList())
                            .build())
                    .build();
        }

        HikvisionFingerPrintCondDTO.FingerPrintCondData condData = cond.getFingerPrintCond();
        String searchID = condData.getSearchID() != null ? condData.getSearchID() : "";
        String employeeNo = condData.getEmployeeNo();

        if (employeeNo == null || employeeNo.trim().isEmpty()) {
            return HikvisionFingerPrintInfoDTO.builder()
                    .fingerPrintInfo(HikvisionFingerPrintInfoDTO.FingerPrintInfoData.builder()
                            .searchID(searchID)
                            .status("NoFP")
                            .fingerPrintList(Collections.emptyList())
                            .build())
                    .build();
        }

        HikvisionPerson person = personRepository.findByEquipmentIdAndEmployeeNo(equipmentId, employeeNo.trim())
                .orElse(null);
        if (person == null) {
            return HikvisionFingerPrintInfoDTO.builder()
                    .fingerPrintInfo(HikvisionFingerPrintInfoDTO.FingerPrintInfoData.builder()
                            .searchID(searchID)
                            .status("NoFP")
                            .fingerPrintList(Collections.emptyList())
                            .build())
                    .build();
        }

        List<HikvisionFingerprint> list = fingerprintRepository.findByPerson(person);
        if (condData.getFingerPrintID() != null) {
            list = list.stream()
                    .filter(fp -> condData.getFingerPrintID().equals(fp.getFingerPrintID()))
                    .collect(Collectors.toList());
        }

        if (list.isEmpty()) {
            return HikvisionFingerPrintInfoDTO.builder()
                    .fingerPrintInfo(HikvisionFingerPrintInfoDTO.FingerPrintInfoData.builder()
                            .searchID(searchID)
                            .status("NoFP")
                            .fingerPrintList(Collections.emptyList())
                            .build())
                    .build();
        }

        List<HikvisionFingerPrintInfoDTO.FingerPrintItem> items = list.stream().map(fp -> {
            List<Integer> leaderList = null;
            if (fp.getLeaderFP() != null && !fp.getLeaderFP().isEmpty()) {
                leaderList = Arrays.stream(fp.getLeaderFP().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .map(Integer::parseInt)
                        .collect(Collectors.toList());
            }
            return HikvisionFingerPrintInfoDTO.FingerPrintItem.builder()
                    .cardReaderNo(fp.getCardReaderNo())
                    .fingerPrintID(fp.getFingerPrintID())
                    .fingerType(fp.getFingerType())
                    .fingerData(fp.getFingerData())
                    .leaderFP(leaderList)
                    .build();
        }).collect(Collectors.toList());

        return HikvisionFingerPrintInfoDTO.builder()
                .fingerPrintInfo(HikvisionFingerPrintInfoDTO.FingerPrintInfoData.builder()
                        .searchID(searchID)
                        .status("OK")
                        .fingerPrintList(items)
                        .build())
                .build();
    }

    @Transactional
    public HikvisionResponseStatusDTO deleteFingerprints(Long equipmentId, HikvisionFingerPrintDeleteDTO request) {
        if (request == null || request.getFingerPrintDelete() == null) {
            return HikvisionResponseStatusDTO.badParameters("No delete parameters provided");
        }
        Equipment equipment = validateAndGetEquipment(equipmentId);
        HikvisionFingerPrintDeleteDTO.FingerPrintDeleteData data = request.getFingerPrintDelete();

        if (data.getEmployeeNoDetail() != null) {
            String employeeNo = data.getEmployeeNoDetail().getEmployeeNo();
            if (employeeNo != null && !employeeNo.trim().isEmpty()) {
                HikvisionPerson person = personRepository.findByEquipmentIdAndEmployeeNo(equipmentId, employeeNo.trim())
                        .orElse(null);
                if (person != null) {
                    List<Integer> fingerIDs = data.getEmployeeNoDetail().getFingerPrintID();
                    if (fingerIDs != null && !fingerIDs.isEmpty()) {
                        fingerprintRepository.deleteByEquipmentAndPersonAndFingerPrintIDIn(equipment, person, fingerIDs);
                    } else {
                        fingerprintRepository.deleteByEquipmentAndPerson(equipment, person);
                    }
                }
            }
        } else if (data.getCardReaderDetail() != null && Boolean.TRUE.equals(data.getCardReaderDetail().getClearAllCardReader())) {
            List<HikvisionFingerprint> all = fingerprintRepository.findByEquipment(equipment);
            fingerprintRepository.deleteAll(all);
        }

        return HikvisionResponseStatusDTO.ok();
    }

    public HikvisionFingerPrintDeleteProcessDTO getDeleteProcess(Long equipmentId) {
        validateAndGetEquipment(equipmentId);
        return HikvisionFingerPrintDeleteProcessDTO.builder()
                .fingerPrintDeleteProcess(HikvisionFingerPrintDeleteProcessDTO.FingerPrintDeleteProcessData.builder()
                        .status("success")
                        .build())
                .build();
    }

    public HikvisionCaptureFingerPrintDTO captureFingerprint(Long equipmentId, HikvisionCaptureFingerPrintCondDTO cond) {
        validateAndGetEquipment(equipmentId);
        int fingerNo = 1;
        if (cond != null && cond.getCaptureFingerPrintCond() != null && cond.getCaptureFingerPrintCond().getFingerNo() != null) {
            fingerNo = cond.getCaptureFingerPrintCond().getFingerNo();
        }

        // Realistic synthetic template Base64
        String mockTemplate = "MzAxJCvpJFiId03BFFiIb0LZJTiID1VtJEis5VDRJUiEg1RlFhiUh2rVFTiADI65JYh8FpVZFbiUEmidFkiUFK6VFAjB6cbBFFi3OsuZ" +
                "JViQKeIVJcicoMhBFnisJOdtJYiUOq6VFpignbepFgitqNKZJpikI+YxJliULbxdJoiolybhJSighYFNJmh4hoOVFmiEgopZFmiQE4udFniQGr5l" +
                "FMjAR6VZFaigHLBhFXiUIdbNFniQIuy9JYiUMbb9JoioG9kNJyh4lu8NFQijhvgVJZijbvOlFniALwAAAle4zRxMAQiICApcHFmQbAATBCBL9GTJ==";

        return HikvisionCaptureFingerPrintDTO.builder()
                .captureFingerPrint(HikvisionCaptureFingerPrintDTO.CaptureFingerPrintData.builder()
                        .fingerNo(fingerNo)
                        .fingerPrintQuality(85)
                        .fingerData(mockTemplate)
                        .build())
                .build();
    }

    public HikvisionCapFingerPrintCfgDTO getFingerPrintCfgCapabilities(Long equipmentId) {
        validateAndGetEquipment(equipmentId);
        return HikvisionCapFingerPrintCfgDTO.builder()
                .fingerPrintCfg(HikvisionCapFingerPrintCfgDTO.FingerPrintCfgCapData.builder()
                        .fingerPrintID(Map.of("@min", 1, "@max", 10))
                        .fingerType(Map.of("@opt", "normalFP,hijackFP,patrolFP,superFP,dismissingFP"))
                        .leaderFP(Map.of("@min", 1, "@max", 32))
                        .checkEmployeeNo("true,false")
                        .build())
                .build();
    }

    public HikvisionCapFingerPrintDeleteDTO getFingerPrintDeleteCapabilities(Long equipmentId) {
        validateAndGetEquipment(equipmentId);
        return HikvisionCapFingerPrintDeleteDTO.builder()
                .fingerPrintDelete(HikvisionCapFingerPrintDeleteDTO.FingerPrintDeleteCapData.builder()
                        .mode(Map.of("@opt", "byEmployeeNo,byCardReader"))
                        .build())
                .build();
    }

    public HikvisionCapCaptureFingerPrintDTO getCaptureFingerPrintCapabilities(Long equipmentId) {
        validateAndGetEquipment(equipmentId);
        return HikvisionCapCaptureFingerPrintDTO.builder()
                .captureFingerPrint(HikvisionCapCaptureFingerPrintDTO.CaptureFingerPrintCapData.builder()
                        .captureFingerPrintCond(Map.of("fingerNo", Map.of("min", 1, "max", 10)))
                        .fingerData(Map.of("min", 1, "max", 768))
                        .fingerNo(Map.of("min", 1, "max", 10))
                        .fingerPrintQuality(Map.of("min", 1, "max", 100))
                        .build())
                .build();
    }

    // UI helper methods
    @Transactional(readOnly = true)
    public List<HikvisionFingerprint> getFingerprintsByPerson(Long personId) {
        HikvisionPerson person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Person not found"));
        return fingerprintRepository.findByPerson(person);
    }

    @Transactional
    public HikvisionFingerprint addFingerprintForPerson(Long personId, Integer fingerPrintID, String fingerType, String fingerData) {
        HikvisionPerson person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Person not found"));
        Equipment equipment = person.getEquipment();

        if (fingerPrintID == null || fingerPrintID < 1 || fingerPrintID > 10) {
            throw new IllegalArgumentException("Dedo deve ser entre 1 e 10");
        }
        if (fingerData == null || fingerData.trim().isEmpty()) {
            throw new IllegalArgumentException("Dados da digital não fornecidos");
        }

        Optional<HikvisionFingerprint> existingOpt = fingerprintRepository.findByEquipmentAndPersonAndFingerPrintID(equipment, person, fingerPrintID);
        HikvisionFingerprint fp;
        if (existingOpt.isPresent()) {
            fp = existingOpt.get();
            fp.setFingerData(fingerData.trim());
            fp.setFingerType(fingerType != null && !fingerType.trim().isEmpty() ? fingerType.trim() : "normalFP");
        } else {
            fp = HikvisionFingerprint.builder()
                    .equipment(equipment)
                    .person(person)
                    .fingerPrintID(fingerPrintID)
                    .fingerType(fingerType != null && !fingerType.trim().isEmpty() ? fingerType.trim() : "normalFP")
                    .fingerData(fingerData.trim())
                    .cardReaderNo(1)
                    .build();
        }
        return fingerprintRepository.save(fp);
    }

    @Transactional
    public void deleteFingerprintForPerson(Long personId, Integer fingerPrintID) {
        HikvisionPerson person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Person not found"));
        Equipment equipment = person.getEquipment();
        fingerprintRepository.findByEquipmentAndPersonAndFingerPrintID(equipment, person, fingerPrintID)
                .ifPresent(fingerprintRepository::delete);
    }
}
