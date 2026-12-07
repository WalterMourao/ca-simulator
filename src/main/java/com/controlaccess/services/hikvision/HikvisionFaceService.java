package com.controlaccess.services.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.hikvision.HikvisionFace;
import com.controlaccess.models.hikvision.HikvisionPerson;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionFaceRepository;
import com.controlaccess.repositories.hikvision.HikvisionPersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class HikvisionFaceService {

    private final EquipmentRepository equipmentRepository;
    private final HikvisionPersonRepository personRepository;
    private final HikvisionFaceRepository faceRepository;

    public HikvisionFaceService(EquipmentRepository equipmentRepository,
                                HikvisionPersonRepository personRepository,
                                HikvisionFaceRepository faceRepository) {
        this.equipmentRepository = equipmentRepository;
        this.personRepository = personRepository;
        this.faceRepository = faceRepository;
    }

    private Equipment validateAndGetEquipment(Long equipmentId) {
        return equipmentRepository.findById(equipmentId)
                .filter(eq -> EquipmentBrand.HIKVISION.equals(eq.getBrand()))
                .orElseThrow(() -> new IllegalArgumentException("Equipment not found or not Hikvision"));
    }

    @Transactional
    public HikvisionResponseStatusDTO recordFace(Long equipmentId, HikvisionFaceInfoDTO request, byte[] imageBytes) {
        if (request == null || request.getFaceInfo() == null) {
            return HikvisionResponseStatusDTO.badParameters("No face info provided");
        }
        String employeeNo = request.getFaceInfo().getEmployeeNo();
        if (employeeNo == null || employeeNo.trim().isEmpty()) {
            return HikvisionResponseStatusDTO.badParameters("employeeNo is required");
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

        String faceLibType = request.getFaceInfo().getFaceLibType();
        if (faceLibType == null || faceLibType.trim().isEmpty()) {
            faceLibType = "blackFD";
        }

        return saveOrUpdateFace(equipment, person, faceLibType, imageBytes);
    }

    @Transactional
    public HikvisionResponseStatusDTO setUpFace(Long equipmentId, HikvisionFPIDDTO request, byte[] imageBytes) {
        if (request == null || request.getFpid() == null || request.getFpid().trim().isEmpty()) {
            return HikvisionResponseStatusDTO.badParameters("FPID is required");
        }
        Equipment equipment = validateAndGetEquipment(equipmentId);

        HikvisionPerson person = personRepository.findByEquipmentIdAndEmployeeNo(equipmentId, request.getFpid().trim())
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

        String faceLibType = request.getFaceLibType();
        if (faceLibType == null || faceLibType.trim().isEmpty()) {
            faceLibType = "blackFD";
        }

        return saveOrUpdateFace(equipment, person, faceLibType, imageBytes);
    }

    private HikvisionResponseStatusDTO saveOrUpdateFace(Equipment equipment, HikvisionPerson person, String faceLibType, byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            return HikvisionResponseStatusDTO.badParameters("Face image data is required");
        }

        HikvisionFace face = faceRepository.findByEquipmentIdAndPersonEmployeeNoAndFaceLibType(
                equipment.getId(), person.getEmployeeNo(), faceLibType)
                .orElse(null);

        if (face == null) {
            face = HikvisionFace.builder()
                    .equipment(equipment)
                    .person(person)
                    .faceLibType(faceLibType)
                    .imageBytes(imageBytes)
                    .contentType("image/jpeg")
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            faceRepository.save(face);
            face.setFaceUrl("/equipment/" + equipment.getId() + "/HikGatewayStorage/pic?faceId=" + face.getId());
            faceRepository.save(face);
        } else {
            face.setImageBytes(imageBytes);
            face.setUpdatedAt(LocalDateTime.now());
            if (face.getFaceUrl() == null || face.getFaceUrl().isEmpty()) {
                face.setFaceUrl("/equipment/" + equipment.getId() + "/HikGatewayStorage/pic?faceId=" + face.getId());
            }
            faceRepository.save(face);
        }

        return HikvisionResponseStatusDTO.ok();
    }

    @Transactional(readOnly = true)
    public HikvisionFaceInfoCountDTO countFaces(Long equipmentId) {
        validateAndGetEquipment(equipmentId);
        int count = faceRepository.countByEquipmentId(equipmentId);
        return HikvisionFaceInfoCountDTO.builder()
                .faceInfoCount(new HikvisionFaceInfoCountDTO.FaceInfoCountItem(count))
                .build();
    }

    @Transactional(readOnly = true)
    public HikvisionFaceInfoSearchDTO searchFaces(Long equipmentId, HikvisionFaceInfoSearchCondDTO request) {
        validateAndGetEquipment(equipmentId);

        List<HikvisionFace> faces;
        String fpid = (request != null && request.getFaceInfoSearchCond() != null)
                ? request.getFaceInfoSearchCond().getFpid() : null;
        String faceLibType = (request != null && request.getFaceInfoSearchCond() != null)
                ? request.getFaceInfoSearchCond().getFaceLibType() : null;

        if (fpid != null && !fpid.trim().isEmpty()) {
            if (faceLibType != null && !faceLibType.trim().isEmpty()) {
                faces = faceRepository.findByEquipmentIdAndPersonEmployeeNoAndFaceLibType(equipmentId, fpid.trim(), faceLibType.trim())
                        .map(Collections::singletonList)
                        .orElse(Collections.emptyList());
            } else {
                faces = faceRepository.findByEquipmentIdAndPersonEmployeeNo(equipmentId, fpid.trim())
                        .map(Collections::singletonList)
                        .orElse(Collections.emptyList());
            }
        } else {
            faces = faceRepository.findByEquipmentIdOrderByCreatedAtDesc(equipmentId);
            if (faceLibType != null && !faceLibType.trim().isEmpty()) {
                faces = faces.stream()
                        .filter(f -> faceLibType.trim().equalsIgnoreCase(f.getFaceLibType()))
                        .collect(Collectors.toList());
            }
        }

        int totalMatches = faces.size();
        int position = 0;
        int maxResults = 30;
        if (request != null && request.getFaceInfoSearchCond() != null) {
            position = Math.max(0, request.getFaceInfoSearchCond().getSearchResultPosition());
            if (request.getFaceInfoSearchCond().getMaxResults() > 0) {
                maxResults = request.getFaceInfoSearchCond().getMaxResults();
            }
        }

        List<HikvisionFace> pageItems;
        if (position >= totalMatches) {
            pageItems = Collections.emptyList();
        } else {
            int toIndex = Math.min(position + maxResults, totalMatches);
            pageItems = faces.subList(position, toIndex);
        }

        List<HikvisionFaceInfoSearchDTO.MatchItem> matchItems = pageItems.stream()
                .map(f -> HikvisionFaceInfoSearchDTO.MatchItem.builder()
                        .faceUrl(f.getFaceUrl())
                        .fpid(f.getPerson().getEmployeeNo())
                        .build())
                .collect(Collectors.toList());

        String statusStrg = totalMatches == 0 ? "NO MATCH" : (position + matchItems.size() >= totalMatches ? "OK" : "MORE");

        return HikvisionFaceInfoSearchDTO.builder()
                .faceInfoSearch(HikvisionFaceInfoSearchDTO.FaceInfoSearchItem.builder()
                        .responseStatusStrg(statusStrg)
                        .numOfMatches(matchItems.size())
                        .totalMatches(totalMatches)
                        .matchList(matchItems)
                        .build())
                .build();
    }

    @Transactional
    public HikvisionResponseStatusDTO deleteFaces(Long equipmentId, HikvisionFaceInfoDelCondDTO request) {
        validateAndGetEquipment(equipmentId);
        if (request == null || request.getFaceInfoDelCond() == null) {
            return HikvisionResponseStatusDTO.badParameters("No delete condition provided");
        }

        List<HikvisionFaceInfoDelCondDTO.EmployeeNoItem> employeeList = request.getFaceInfoDelCond().getEmployeeNoList();
        if (employeeList == null || employeeList.isEmpty()) {
            return HikvisionResponseStatusDTO.badParameters("EmployeeNoList is required");
        }

        List<String> employeeNos = employeeList.stream()
                .map(HikvisionFaceInfoDelCondDTO.EmployeeNoItem::getEmployeeNo)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());

        if (employeeNos.isEmpty()) {
            return HikvisionResponseStatusDTO.badParameters("EmployeeNoList cannot be empty");
        }

        faceRepository.deleteByEquipmentIdAndPersonEmployeeNoIn(equipmentId, employeeNos);
        return HikvisionResponseStatusDTO.ok();
    }

    @Transactional(readOnly = true)
    public byte[] getFaceImageBytes(Long equipmentId, Long faceId) {
        return faceRepository.findById(faceId)
                .filter(f -> equipmentId == null || f.getEquipment().getId().equals(equipmentId))
                .map(HikvisionFace::getImageBytes)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public byte[] getFaceImageBytesByPersonId(Long personId) {
        List<HikvisionFace> faces = faceRepository.findByPersonIdOrderByCreatedAtDesc(personId);
        if (faces.isEmpty()) {
            return null;
        }
        return faces.get(0).getImageBytes();
    }

    @Transactional
    public void savePersonFace(Long equipmentId, Long personId, byte[] imageBytes) {
        Equipment equipment = validateAndGetEquipment(equipmentId);
        HikvisionPerson person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Person not found"));
        saveOrUpdateFace(equipment, person, "blackFD", imageBytes);
    }

    @Transactional
    public void deletePersonFace(Long personId) {
        List<HikvisionFace> faces = faceRepository.findByPersonIdOrderByCreatedAtDesc(personId);
        if (!faces.isEmpty()) {
            faceRepository.deleteAll(faces);
        }
    }
}
