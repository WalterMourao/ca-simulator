package com.controlaccess.repositories;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EquipmentRepository extends JpaRepository<Equipment, Long> {
    Optional<Equipment> findByPort(Integer port);
    List<Equipment> findByActiveTrue();
    Optional<Equipment> findByIdAndActiveTrue(Long id);
    List<Equipment> findByBrandAndActiveTrue(EquipmentBrand brand);
}
