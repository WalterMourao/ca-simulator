package com.controlaccess.services.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.hikvision.HikvisionPerson;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionPersonRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class HikvisionPersonService {

    private final HikvisionPersonRepository personRepository;
    private final EquipmentRepository equipmentRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Map equipmentId -> latest delete process status ("success", "failed", "processing")
    private final Map<Long, String> deleteProcessStatusMap = new ConcurrentHashMap<>();

    public HikvisionPersonService(HikvisionPersonRepository personRepository,
                                  EquipmentRepository equipmentRepository) {
        this.personRepository = personRepository;
        this.equipmentRepository = equipmentRepository;
    }

    public HikvisionAccessControlCapDTO getCapabilities(Long equipmentId) {
        return HikvisionAccessControlCapDTO.defaultCapabilities();
    }

    @Transactional
    public HikvisionUserInfoOutListDTO recordPersons(Long equipmentId, HikvisionUserInfoListDTO request) {
        if (request == null || request.getUserInfo() == null || request.getUserInfo().isEmpty()) {
            throw new IllegalArgumentException("No person records provided");
        }
        if (request.getUserInfo().size() > 30) {
            throw new IllegalArgumentException("Up to 30 persons can be added for one time");
        }

        Equipment equipment = equipmentRepository.findById(equipmentId).orElseThrow(
                () -> new IllegalArgumentException("Equipment not found: " + equipmentId)
        );

        List<HikvisionUserInfoOutListDTO.UserInfoOutItem> outItems = new ArrayList<>();

        for (HikvisionUserInfoDTO dto : request.getUserInfo()) {
            String empNo = dto.getEmployeeNo();
            if (empNo == null || empNo.trim().isEmpty()) {
                outItems.add(HikvisionUserInfoOutListDTO.UserInfoOutItem.builder()
                        .employeeNo("")
                        .statusCode(4)
                        .statusString("Invalid Operation")
                        .subStatusCode("badParameters")
                        .errorCode(0x40000004)
                        .errorMsg("employeeNo is required")
                        .build());
                continue;
            }

            try {
                Optional<HikvisionPerson> existing = personRepository.findByEquipmentIdAndEmployeeNo(equipmentId, empNo);
                HikvisionPerson person = existing.orElseGet(() -> HikvisionPerson.builder()
                        .equipment(equipment)
                        .employeeNo(empNo)
                        .document(empNo)
                        .build());

                if (dto.getName() != null) person.setName(dto.getName());
                if (dto.getUserType() != null) person.setUserType(dto.getUserType());
                if (dto.getDoorRight() != null) person.setDoorRight(dto.getDoorRight());
                if (dto.getPassword() != null) person.setPassword(dto.getPassword());
                if (dto.getLocalUIRight() != null) person.setLocalUiRight(dto.getLocalUIRight());
                if (dto.getGender() != null) person.setGender(dto.getGender());

                if (dto.getValid() != null) {
                    if (dto.getValid().getEnable() != null) person.setEnableValid(dto.getValid().getEnable());
                    if (dto.getValid().getBeginTime() != null) person.setValidBeginTime(dto.getValid().getBeginTime());
                    if (dto.getValid().getEndTime() != null) person.setValidEndTime(dto.getValid().getEndTime());
                    if (dto.getValid().getTimeType() != null) person.setTimeType(dto.getValid().getTimeType());
                }

                person.setApiPayload(objectMapper.writeValueAsString(dto));
                personRepository.save(person);

                outItems.add(HikvisionUserInfoOutListDTO.UserInfoOutItem.builder()
                        .employeeNo(empNo)
                        .statusCode(1)
                        .statusString("OK")
                        .subStatusCode("ok")
                        .errorCode(0)
                        .errorMsg("OK")
                        .build());
            } catch (Exception e) {
                outItems.add(HikvisionUserInfoOutListDTO.UserInfoOutItem.builder()
                        .employeeNo(empNo)
                        .statusCode(4)
                        .statusString("Invalid Operation")
                        .subStatusCode("badParameters")
                        .errorCode(0x40000004)
                        .errorMsg(e.getMessage())
                        .build());
            }
        }

        return HikvisionUserInfoOutListDTO.builder()
                .userInfoOutList(HikvisionUserInfoOutListDTO.UserInfoOutList.builder()
                        .userInfoOut(outItems)
                        .build())
                .build();
    }

    @Transactional
    public HikvisionResponseStatusDTO modifyPerson(Long equipmentId, HikvisionEditUserInfoDTO request) {
        if (request == null || request.getUserInfo() == null || request.getUserInfo().getEmployeeNo() == null) {
            return HikvisionResponseStatusDTO.badParameters("employeeNo is required");
        }

        HikvisionUserInfoDTO dto = request.getUserInfo();
        String empNo = dto.getEmployeeNo();

        Optional<HikvisionPerson> optPerson = personRepository.findByEquipmentIdAndEmployeeNo(equipmentId, empNo);
        if (optPerson.isEmpty()) {
            return HikvisionResponseStatusDTO.notFound("Person not found with employeeNo: " + empNo);
        }

        HikvisionPerson person = optPerson.get();
        if (dto.getName() != null) person.setName(dto.getName());
        if (dto.getUserType() != null) person.setUserType(dto.getUserType());
        if (dto.getDoorRight() != null) person.setDoorRight(dto.getDoorRight());
        if (dto.getPassword() != null) person.setPassword(dto.getPassword());
        if (dto.getLocalUIRight() != null) person.setLocalUiRight(dto.getLocalUIRight());
        if (dto.getGender() != null) person.setGender(dto.getGender());

        if (dto.getValid() != null) {
            if (dto.getValid().getEnable() != null) person.setEnableValid(dto.getValid().getEnable());
            if (dto.getValid().getBeginTime() != null) person.setValidBeginTime(dto.getValid().getBeginTime());
            if (dto.getValid().getEndTime() != null) person.setValidEndTime(dto.getValid().getEndTime());
            if (dto.getValid().getTimeType() != null) person.setTimeType(dto.getValid().getTimeType());
        }

        try {
            person.setApiPayload(objectMapper.writeValueAsString(dto));
        } catch (Exception ignored) {}

        personRepository.save(person);
        return HikvisionResponseStatusDTO.ok();
    }

    public HikvisionUserInfoCountDTO getPersonCount(Long equipmentId) {
        long count = personRepository.countByEquipmentId(equipmentId);
        return HikvisionUserInfoCountDTO.builder()
                .userInfoCount(HikvisionUserInfoCountDTO.UserInfoCount.builder()
                        .userNumber((int) count)
                        .build())
                .build();
    }

    public HikvisionUserInfoSearchDTO searchPersons(Long equipmentId, HikvisionUserInfoSearchCondDTO searchCond) {
        List<HikvisionPerson> allPersons = personRepository.findByEquipmentIdOrderByEmployeeNoAsc(equipmentId);

        String searchId = "search_1";
        int position = 0;
        int maxResults = 30;
        List<String> filterEmployeeNos = null;

        if (searchCond != null && searchCond.getUserInfoSearchCond() != null) {
            HikvisionUserInfoSearchCondDTO.UserInfoSearchCond cond = searchCond.getUserInfoSearchCond();
            if (cond.getSearchID() != null) searchId = cond.getSearchID();
            if (cond.getSearchResultPosition() != null) position = Math.max(0, cond.getSearchResultPosition());
            if (cond.getMaxResults() != null && cond.getMaxResults() > 0) maxResults = cond.getMaxResults();
            if (cond.getEmployeeNoList() != null && !cond.getEmployeeNoList().isEmpty()) {
                filterEmployeeNos = cond.getEmployeeNoList().stream()
                        .map(HikvisionUserInfoSearchCondDTO.EmployeeNoItem::getEmployeeNo)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());
            }
        }

        List<HikvisionPerson> filtered = allPersons;
        if (filterEmployeeNos != null && !filterEmployeeNos.isEmpty()) {
            Set<String> filterSet = new HashSet<>(filterEmployeeNos);
            filtered = allPersons.stream()
                    .filter(p -> filterSet.contains(p.getEmployeeNo()) || filterSet.contains(p.getDocument()))
                    .collect(Collectors.toList());
        }

        int totalMatches = filtered.size();
        List<HikvisionPerson> paged;
        if (position >= totalMatches) {
            paged = Collections.emptyList();
        } else {
            int toIndex = Math.min(position + maxResults, totalMatches);
            paged = filtered.subList(position, toIndex);
        }

        List<HikvisionUserInfoDTO> dtoList = paged.stream().map(this::mapToDTO).collect(Collectors.toList());

        return HikvisionUserInfoSearchDTO.builder()
                .userInfoSearch(HikvisionUserInfoSearchDTO.UserInfoSearch.builder()
                        .searchID(searchId)
                        .responseStatusStrg("OK")
                        .numOfMatches(dtoList.size())
                        .totalMatches(totalMatches)
                        .userInfo(dtoList)
                        .build())
                .build();
    }

    @Transactional
    public HikvisionResponseStatusDTO deletePersons(Long equipmentId, HikvisionUserInfoDetailDTO request) {
        if (request == null || request.getUserInfoDetail() == null) {
            deleteProcessStatusMap.put(equipmentId, "failed");
            return HikvisionResponseStatusDTO.badParameters("UserInfoDetail is required");
        }

        String mode = request.getUserInfoDetail().getMode();
        try {
            if ("all".equalsIgnoreCase(mode)) {
                personRepository.deleteByEquipmentId(equipmentId);
                deleteProcessStatusMap.put(equipmentId, "success");
                return HikvisionResponseStatusDTO.ok();
            } else if ("byEmployeeNo".equalsIgnoreCase(mode)) {
                List<HikvisionUserInfoDetailDTO.EmployeeNoItem> items = request.getUserInfoDetail().getEmployeeNoList();
                if (items != null && !items.isEmpty()) {
                    List<String> empNos = items.stream()
                            .map(HikvisionUserInfoDetailDTO.EmployeeNoItem::getEmployeeNo)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toList());
                    personRepository.deleteByEquipmentIdAndEmployeeNoIn(equipmentId, empNos);
                }
                deleteProcessStatusMap.put(equipmentId, "success");
                return HikvisionResponseStatusDTO.ok();
            } else {
                deleteProcessStatusMap.put(equipmentId, "failed");
                return HikvisionResponseStatusDTO.badParameters("Invalid delete mode: " + mode);
            }
        } catch (Exception e) {
            deleteProcessStatusMap.put(equipmentId, "failed");
            return HikvisionResponseStatusDTO.badParameters(e.getMessage());
        }
    }

    public HikvisionUserInfoDetailDeleteProcessDTO getDeleteProcess(Long equipmentId) {
        String status = deleteProcessStatusMap.getOrDefault(equipmentId, "success");
        return HikvisionUserInfoDetailDeleteProcessDTO.builder()
                .userInfoDetailDeleteProcess(HikvisionUserInfoDetailDeleteProcessDTO.UserInfoDetailDeleteProcess.builder()
                        .status(status)
                        .build())
                .build();
    }

    public HikvisionUserInfoDTO mapToDTO(HikvisionPerson p) {
        return HikvisionUserInfoDTO.builder()
                .employeeNo(p.getEmployeeNo() != null ? p.getEmployeeNo() : p.getDocument())
                .name(p.getName())
                .userType(p.getUserType())
                .doorRight(p.getDoorRight())
                .password(p.getPassword())
                .localUIRight(p.getLocalUiRight())
                .gender(p.getGender())
                .valid(HikvisionUserInfoDTO.ValidPeriod.builder()
                        .enable(p.getEnableValid())
                        .beginTime(p.getValidBeginTime())
                        .endTime(p.getValidEndTime())
                        .timeType(p.getTimeType())
                        .build())
                .build();
    }
}
