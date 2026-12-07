package com.controlaccess.repositories.hikvision;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.hikvision.HikvisionFingerprint;
import com.controlaccess.models.hikvision.HikvisionPerson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HikvisionFingerprintRepository extends JpaRepository<HikvisionFingerprint, Long> {

    List<HikvisionFingerprint> findByEquipment(Equipment equipment);

    List<HikvisionFingerprint> findByEquipmentAndPerson(Equipment equipment, HikvisionPerson person);

    List<HikvisionFingerprint> findByPerson(HikvisionPerson person);

    Optional<HikvisionFingerprint> findByPersonAndFingerPrintID(HikvisionPerson person, Integer fingerPrintID);

    Optional<HikvisionFingerprint> findByEquipmentAndPersonAndFingerPrintID(Equipment equipment, HikvisionPerson person, Integer fingerPrintID);

    long countByEquipment(Equipment equipment);

    void deleteByEquipmentAndPerson(Equipment equipment, HikvisionPerson person);

    void deleteByEquipmentAndPersonAndFingerPrintIDIn(Equipment equipment, HikvisionPerson person, List<Integer> fingerPrintIDs);
}
