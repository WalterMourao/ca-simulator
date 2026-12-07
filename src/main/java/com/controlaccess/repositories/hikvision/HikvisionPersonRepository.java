package com.controlaccess.repositories.hikvision;

import com.controlaccess.models.hikvision.HikvisionPerson;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface HikvisionPersonRepository extends JpaRepository<HikvisionPerson, Long> {

    List<HikvisionPerson> findByEquipmentId(Long equipmentId);

    List<HikvisionPerson> findByEquipmentIdOrderByEmployeeNoAsc(Long equipmentId);

    Page<HikvisionPerson> findByEquipmentId(Long equipmentId, Pageable pageable);

    @Query("SELECT p FROM HikvisionPerson p WHERE p.equipment.id = :equipmentId AND (p.employeeNo = :employeeNo OR p.document = :employeeNo)")
    Optional<HikvisionPerson> findByEquipmentIdAndEmployeeNo(@Param("equipmentId") Long equipmentId, @Param("employeeNo") String employeeNo);

    default Optional<HikvisionPerson> findByEquipmentIdAndDocument(Long equipmentId, String document) {
        return findByEquipmentIdAndEmployeeNo(equipmentId, document);
    }

    long countByEquipmentId(Long equipmentId);

    @Query("SELECT p FROM HikvisionPerson p WHERE p.equipment.id = :equipmentId AND (p.employeeNo IN :employeeNos OR p.document IN :employeeNos)")
    List<HikvisionPerson> findByEquipmentIdAndEmployeeNoIn(@Param("equipmentId") Long equipmentId, @Param("employeeNos") Collection<String> employeeNos);

    @Modifying
    @Query("DELETE FROM HikvisionPerson p WHERE p.equipment.id = :equipmentId AND (p.employeeNo IN :employeeNos OR p.document IN :employeeNos)")
    void deleteByEquipmentIdAndEmployeeNoIn(@Param("equipmentId") Long equipmentId, @Param("employeeNos") Collection<String> employeeNos);

    @Modifying
    @Query("DELETE FROM HikvisionPerson p WHERE p.equipment.id = :equipmentId")
    void deleteByEquipmentId(@Param("equipmentId") Long equipmentId);
}
