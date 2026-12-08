package com.controlaccess.services;

import com.controlaccess.models.AccessLog;
import com.controlaccess.repositories.AccessLogRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AccessLogService {

    private final AccessLogRepository accessLogRepository;

    public AccessLogService(AccessLogRepository accessLogRepository) {
        this.accessLogRepository = accessLogRepository;
    }

    public void save(AccessLog log) {
        accessLogRepository.save(log);
    }

    public List<AccessLog> getRecentLogs() {
        return accessLogRepository.findTop5ByOrderByTimestampDesc();
    }

    public List<AccessLog> getAllLogs() {
        return accessLogRepository.findAllByOrderByTimestampDesc();
    }

    public List<AccessLog> getLogsByEquipmentId(Long equipmentId) {
        return accessLogRepository.findByEquipmentIdOrderByTimestampDesc(equipmentId);
    }
}
