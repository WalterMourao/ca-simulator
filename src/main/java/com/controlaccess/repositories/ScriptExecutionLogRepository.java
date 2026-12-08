package com.controlaccess.repositories;

import com.controlaccess.models.ScriptExecutionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ScriptExecutionLogRepository extends JpaRepository<ScriptExecutionLog, Long> {
    List<ScriptExecutionLog> findTop20ByScriptIdOrderByExecutionTimeDesc(Long scriptId);
    List<ScriptExecutionLog> findTop50ByOrderByExecutionTimeDesc();
    long deleteByExecutionTimeBefore(LocalDateTime cutoff);
}
