package com.controlaccess.services;

import com.controlaccess.dto.EquipmentLogViewDTO;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentLogSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EquipmentLoggingService {

    private static final Logger equipmentLogger = LoggerFactory.getLogger("com.controlaccess.equipment");
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @Value("${equipment.log.dir:logs/equipments}")
    private String logDir;

    private final Map<Long, EquipmentLogSession> activeSessions = new ConcurrentHashMap<>();
    private final Map<Long, EquipmentLogSession> lastSessions = new ConcurrentHashMap<>();

    public synchronized EquipmentLogSession startSession(Long equipmentId, EquipmentBrand brand) {
        String brandStr = brand != null ? brand.name().toLowerCase().replace("_", "") : "controlid";
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMATTER);
        String baseName = brandStr + "-" + equipmentId + "-" + timestamp;

        EquipmentLogSession session = EquipmentLogSession.builder()
                .equipmentId(equipmentId)
                .brand(brandStr)
                .startTimestamp(timestamp)
                .logFileName(baseName)
                .active(true)
                .build();

        activeSessions.put(equipmentId, session);
        lastSessions.put(equipmentId, session);

        // Ensure target directory exists before logging
        File dir = new File(logDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // Write initial session start marker
        writeLog(equipmentId, "INFO", "Sessão de log iniciada para o equipamento " + equipmentId + " (" + brandStr + ")");

        return session;
    }

    public synchronized void stopSession(Long equipmentId) {
        EquipmentLogSession session = activeSessions.get(equipmentId);
        if (session != null) {
            writeLog(equipmentId, "INFO", "Sessão de log finalizada para o equipamento " + equipmentId);
            session.setActive(false);
            activeSessions.remove(equipmentId);
            lastSessions.put(equipmentId, session);
        }
    }

    public EquipmentLogSession getActiveSession(Long equipmentId) {
        return activeSessions.get(equipmentId);
    }

    public void writeLog(Long equipmentId, String level, String message) {
        writeLog(equipmentId, null, level, message);
    }

    public void writeLog(Long equipmentId, EquipmentBrand brand, String level, String message) {
        EquipmentLogSession session = activeSessions.get(equipmentId);
        String logFileKey;
        String brandStr;

        if (session != null) {
            logFileKey = session.getLogFileName();
            brandStr = session.getBrand();
        } else {
            EquipmentLogSession lastSession = lastSessions.get(equipmentId);
            if (lastSession != null) {
                logFileKey = lastSession.getLogFileName();
                brandStr = lastSession.getBrand();
            } else {
                brandStr = (brand != null) ? brand.name().toLowerCase().replace("_", "") : "controlid";
                // Fallback session file name matching FR-002: <marca>-<id>-<timestamp>
                String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMATTER);
                logFileKey = brandStr + "-" + equipmentId + "-" + timestamp;
                EquipmentLogSession fallbackSession = EquipmentLogSession.builder()
                        .equipmentId(equipmentId)
                        .brand(brandStr)
                        .startTimestamp(timestamp)
                        .logFileName(logFileKey)
                        .active(false)
                        .build();
                lastSessions.put(equipmentId, fallbackSession);
            }
        }

        try {
            MDC.put("equipmentLogFile", logFileKey);
            MDC.put("equipmentId", String.valueOf(equipmentId));
            MDC.put("equipmentBrand", brandStr);

            if ("ERROR".equalsIgnoreCase(level)) {
                equipmentLogger.error(message);
            } else if ("WARN".equalsIgnoreCase(level)) {
                equipmentLogger.warn(message);
            } else {
                equipmentLogger.info(message);
            }
        } finally {
            MDC.remove("equipmentLogFile");
            MDC.remove("equipmentId");
            MDC.remove("equipmentBrand");
        }
    }

    public File resolveLatestLogFile(Long equipmentId, String brandStr) {
        // 1. Fast check: active session file
        EquipmentLogSession session = activeSessions.get(equipmentId);
        if (session != null && session.getLogFileName() != null) {
            File activeFile = new File(logDir, session.getLogFileName() + ".log");
            if (activeFile.exists()) {
                return activeFile;
            }
        }

        // 2. Check last known session file
        EquipmentLogSession lastSession = lastSessions.get(equipmentId);
        if (lastSession != null && lastSession.getLogFileName() != null) {
            File lastFile = new File(logDir, lastSession.getLogFileName() + ".log");
            if (lastFile.exists()) {
                return lastFile;
            }
        }

        // 3. Scan directory on disk
        File dir = new File(logDir);
        if (!dir.exists() || !dir.isDirectory()) {
            return null;
        }

        String prefix = (brandStr != null && !brandStr.isEmpty() ? brandStr.toLowerCase().replace("_", "") : "") + "-" + equipmentId + "-";
        File[] files = dir.listFiles((d, name) -> {
            if (name.endsWith(".log")) {
                if (brandStr != null && !brandStr.isEmpty()) {
                    return name.startsWith(prefix);
                }
                return name.contains("-" + equipmentId + "-");
            }
            return false;
        });

        if (files == null || files.length == 0) {
            return null;
        }

        // Prefer the base session file over rolled files if timestamps are equal, or most recently modified
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
        return files[0];
    }

    public List<String> readRecentLines(File file, int maxLines) {
        if (file == null || !file.exists() || !file.canRead()) {
            return Collections.emptyList();
        }

        LinkedList<String> buffer = new LinkedList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                buffer.add(line);
                if (buffer.size() > maxLines) {
                    buffer.removeFirst();
                }
            }
        } catch (Exception e) {
            return Collections.singletonList("[ERRO ao ler arquivo de log: " + e.getMessage() + "]");
        }

        // Reverse to display newest first
        Collections.reverse(buffer);
        return new ArrayList<>(buffer);
    }
}
