package com.controlaccess.services.hikvision;

import com.controlaccess.dto.hikvision.*;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.hikvision.HikvisionCard;
import com.controlaccess.models.hikvision.HikvisionPerson;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.repositories.hikvision.HikvisionCardRepository;
import com.controlaccess.repositories.hikvision.HikvisionPersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class HikvisionCardService {

    private final EquipmentRepository equipmentRepository;
    private final HikvisionPersonRepository personRepository;
    private final HikvisionCardRepository cardRepository;

    public HikvisionCardService(EquipmentRepository equipmentRepository,
                                HikvisionPersonRepository personRepository,
                                HikvisionCardRepository cardRepository) {
        this.equipmentRepository = equipmentRepository;
        this.personRepository = personRepository;
        this.cardRepository = cardRepository;
    }

    private Equipment validateAndGetEquipment(Long equipmentId) {
        return equipmentRepository.findById(equipmentId)
                .filter(eq -> EquipmentBrand.HIKVISION.equals(eq.getBrand()))
                .orElseThrow(() -> new IllegalArgumentException("Equipment not found or not Hikvision"));
    }

    @Transactional
    public HikvisionResponseStatusDTO recordCard(Long equipmentId, HikvisionCardInfoDTO request) {
        if (request == null || request.getCardInfo() == null) {
            return HikvisionResponseStatusDTO.badParameters("No card info provided");
        }
        HikvisionCardInfoDTO.CardInfoItem item = request.getCardInfo();
        String employeeNo = item.getEmployeeNo();
        String cardNo = item.getCardNo();

        if (employeeNo == null || employeeNo.trim().isEmpty()) {
            return HikvisionResponseStatusDTO.badParameters("employeeNo is required");
        }
        if (cardNo == null || cardNo.trim().isEmpty()) {
            return HikvisionResponseStatusDTO.badParameters("cardNo is required");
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

        if (cardRepository.existsByEquipmentIdAndCardNo(equipmentId, cardNo.trim())) {
            return HikvisionResponseStatusDTO.builder()
                    .statusCode(4)
                    .statusString("Invalid Operation")
                    .subStatusCode("cardNoAlreadyExist")
                    .errorCode(1073807362)
                    .errorMsg("Card No already exists")
                    .build();
        }

        String cardType = item.getCardType();
        if (cardType == null || cardType.trim().isEmpty()) {
            cardType = "normalCard";
        }

        HikvisionCard card = HikvisionCard.builder()
                .cardNo(cardNo.trim())
                .cardType(cardType.trim())
                .person(person)
                .equipment(equipment)
                .build();

        cardRepository.save(card);
        return HikvisionResponseStatusDTO.ok();
    }

    @Transactional(readOnly = true)
    public HikvisionCardInfoCountDTO countCards(Long equipmentId) {
        validateAndGetEquipment(equipmentId);
        int count = cardRepository.countByEquipmentId(equipmentId);
        return HikvisionCardInfoCountDTO.of(count);
    }

    @Transactional(readOnly = true)
    public HikvisionCardInfoSearchDTO searchCards(Long equipmentId, HikvisionCardInfoSearchCondDTO condition) {
        validateAndGetEquipment(equipmentId);

        List<HikvisionCard> allMatching;
        String searchID = "";
        int position = 0;
        int maxResults = 30;

        if (condition != null && condition.getCardInfoSearchCond() != null) {
            HikvisionCardInfoSearchCondDTO.CardInfoSearchCondItem cond = condition.getCardInfoSearchCond();
            searchID = cond.getSearchID() != null ? cond.getSearchID() : "";
            if (cond.getSearchResultPosition() != null && cond.getSearchResultPosition() >= 0) {
                position = cond.getSearchResultPosition();
            }
            if (cond.getMaxResults() != null && cond.getMaxResults() > 0) {
                maxResults = cond.getMaxResults();
            }

            List<String> employeeNos = cond.getEmployeeNoList() != null ?
                    cond.getEmployeeNoList().stream()
                            .map(HikvisionCardInfoDelCondDTO.EmployeeNoItem::getEmployeeNo)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toList()) : Collections.emptyList();

            List<String> cardNos = cond.getCardNoList() != null ?
                    cond.getCardNoList().stream()
                            .map(HikvisionCardInfoDelCondDTO.CardNoItem::getCardNo)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toList()) : Collections.emptyList();

            if (!cardNos.isEmpty()) {
                allMatching = cardRepository.findByEquipmentIdAndCardNoIn(equipmentId, cardNos);
            } else if (!employeeNos.isEmpty()) {
                allMatching = cardRepository.findByEquipmentIdAndPersonEmployeeNoIn(equipmentId, employeeNos);
            } else {
                allMatching = cardRepository.findByEquipmentIdOrderByCardNoAsc(equipmentId);
            }
        } else {
            allMatching = cardRepository.findByEquipmentIdOrderByCardNoAsc(equipmentId);
        }

        int totalMatches = allMatching.size();
        if (totalMatches == 0) {
            return HikvisionCardInfoSearchDTO.builder()
                    .cardInfoSearch(HikvisionCardInfoSearchDTO.CardInfoSearchItem.builder()
                            .searchID(searchID)
                            .responseStatusStrg("NO MATCH")
                            .numOfMatches(0)
                            .totalMatches(0)
                            .cardInfo(Collections.emptyList())
                            .build())
                    .build();
        }

        int start = Math.min(position, totalMatches);
        int end = Math.min(start + maxResults, totalMatches);
        List<HikvisionCard> paged = allMatching.subList(start, end);

        List<HikvisionCardInfoDTO.CardInfoItem> cardItems = paged.stream()
                .map(c -> HikvisionCardInfoDTO.CardInfoItem.builder()
                        .employeeNo(c.getPerson().getEmployeeNo())
                        .cardNo(c.getCardNo())
                        .cardType(c.getCardType())
                        .build())
                .collect(Collectors.toList());

        return HikvisionCardInfoSearchDTO.builder()
                .cardInfoSearch(HikvisionCardInfoSearchDTO.CardInfoSearchItem.builder()
                        .searchID(searchID)
                        .responseStatusStrg("OK")
                        .numOfMatches(cardItems.size())
                        .totalMatches(totalMatches)
                        .cardInfo(cardItems)
                        .build())
                .build();
    }

    @Transactional
    public HikvisionResponseStatusDTO modifyCard(Long equipmentId, HikvisionCardInfoDTO request) {
        if (request == null || request.getCardInfo() == null) {
            return HikvisionResponseStatusDTO.badParameters("No card info provided");
        }
        HikvisionCardInfoDTO.CardInfoItem item = request.getCardInfo();
        String cardNo = item.getCardNo();
        if (cardNo == null || cardNo.trim().isEmpty()) {
            return HikvisionResponseStatusDTO.badParameters("cardNo is required");
        }

        validateAndGetEquipment(equipmentId);

        HikvisionCard card = cardRepository.findByEquipmentIdAndCardNo(equipmentId, cardNo.trim())
                .orElse(null);
        if (card == null) {
            return HikvisionResponseStatusDTO.builder()
                    .statusCode(4)
                    .statusString("Invalid Operation")
                    .subStatusCode("cardNotExist")
                    .errorMsg("Card not found for modification")
                    .build();
        }

        if (item.getCardType() != null && !item.getCardType().trim().isEmpty()) {
            card.setCardType(item.getCardType().trim());
        }

        cardRepository.save(card);
        return HikvisionResponseStatusDTO.ok();
    }

    @Transactional
    public HikvisionResponseStatusDTO deleteCards(Long equipmentId, HikvisionCardInfoDelCondDTO request) {
        validateAndGetEquipment(equipmentId);

        if (request == null || request.getCardInfoDelCond() == null) {
            cardRepository.deleteByEquipmentId(equipmentId);
            return HikvisionResponseStatusDTO.ok();
        }

        HikvisionCardInfoDelCondDTO.CardInfoDelCondItem cond = request.getCardInfoDelCond();
        List<String> cardNos = cond.getCardNoList() != null ?
                cond.getCardNoList().stream()
                        .map(HikvisionCardInfoDelCondDTO.CardNoItem::getCardNo)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList()) : Collections.emptyList();

        List<String> employeeNos = cond.getEmployeeNoList() != null ?
                cond.getEmployeeNoList().stream()
                        .map(HikvisionCardInfoDelCondDTO.EmployeeNoItem::getEmployeeNo)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList()) : Collections.emptyList();

        if (!cardNos.isEmpty() && !employeeNos.isEmpty()) {
            return HikvisionResponseStatusDTO.badParameters("CardNoList and EmployeeNoList are mutually exclusive");
        }

        if (!cardNos.isEmpty()) {
            cardRepository.deleteByEquipmentIdAndCardNoIn(equipmentId, cardNos);
        } else if (!employeeNos.isEmpty()) {
            cardRepository.deleteByEquipmentIdAndPersonEmployeeNoIn(equipmentId, employeeNos);
        } else {
            cardRepository.deleteByEquipmentId(equipmentId);
        }

        return HikvisionResponseStatusDTO.ok();
    }
}
