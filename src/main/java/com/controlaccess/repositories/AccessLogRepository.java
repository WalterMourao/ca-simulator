package com.controlaccess.repositories;

import com.controlaccess.models.AccessLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AccessLogRepository extends JpaRepository<AccessLog, Long> {
    List<AccessLog> findTop5ByOrderByTimestampDesc();
    List<AccessLog> findAllByOrderByTimestampDesc();
    List<AccessLog> findByEquipmentIdOrderByTimestampDesc(Long equipmentId);
    long deleteByTimestampBefore(LocalDateTime cutoff);
}
