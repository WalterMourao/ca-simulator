package com.controlaccess.repositories.hikvision;

import com.controlaccess.models.hikvision.HikvisionCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HikvisionCardRepository extends JpaRepository<HikvisionCard, Long> {

    List<HikvisionCard> findByEquipmentIdOrderByCardNoAsc(Long equipmentId);

    List<HikvisionCard> findByPersonIdOrderByCardNoAsc(Long personId);

    Optional<HikvisionCard> findByEquipmentIdAndCardNo(Long equipmentId, String cardNo);

    boolean existsByEquipmentIdAndCardNo(Long equipmentId, String cardNo);

    int countByEquipmentId(Long equipmentId);

    List<HikvisionCard> findByEquipmentIdAndPersonEmployeeNoIn(Long equipmentId, List<String> employeeNos);

    List<HikvisionCard> findByEquipmentIdAndCardNoIn(Long equipmentId, List<String> cardNos);

    void deleteByEquipmentId(Long equipmentId);

    void deleteByEquipmentIdAndCardNoIn(Long equipmentId, List<String> cardNos);

    void deleteByEquipmentIdAndPersonEmployeeNoIn(Long equipmentId, List<String> employeeNos);
}
