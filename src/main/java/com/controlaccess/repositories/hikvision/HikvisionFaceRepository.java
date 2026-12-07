package com.controlaccess.repositories.hikvision;

import com.controlaccess.models.hikvision.HikvisionFace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HikvisionFaceRepository extends JpaRepository<HikvisionFace, Long> {

    List<HikvisionFace> findByEquipmentIdOrderByCreatedAtDesc(Long equipmentId);

    List<HikvisionFace> findByPersonIdOrderByCreatedAtDesc(Long personId);

    Optional<HikvisionFace> findByEquipmentIdAndPersonEmployeeNo(Long equipmentId, String employeeNo);

    Optional<HikvisionFace> findByEquipmentIdAndPersonEmployeeNoAndFaceLibType(Long equipmentId, String employeeNo, String faceLibType);

    int countByEquipmentId(Long equipmentId);

    List<HikvisionFace> findByEquipmentIdAndPersonEmployeeNoIn(Long equipmentId, List<String> employeeNos);

    void deleteByEquipmentId(Long equipmentId);

    void deleteByEquipmentIdAndPersonEmployeeNoIn(Long equipmentId, List<String> employeeNos);
}
