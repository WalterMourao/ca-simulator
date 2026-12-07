package com.controlaccess.services;

import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentLogSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class EquipmentLoggingServiceTest {

    private EquipmentLoggingService loggingService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        loggingService = new EquipmentLoggingService();
        ReflectionTestUtils.setField(loggingService, "logDir", tempDir.toString());
    }

    @Test
    void testStartAndStopSessionLifecycle() {
        EquipmentLogSession session = loggingService.startSession(1L, EquipmentBrand.CONTROL_ID);
        assertNotNull(session);
        assertEquals(1L, session.getEquipmentId());
        assertEquals("controlid", session.getBrand());
        assertTrue(session.isActive());
        assertTrue(session.getLogFileName().startsWith("controlid-1-"));

        assertEquals(session, loggingService.getActiveSession(1L));

        loggingService.stopSession(1L);
        assertNull(loggingService.getActiveSession(1L));
    }

    @Test
    void testReadRecentLinesOrderAndLimit() throws IOException {
        File logFile = tempDir.resolve("controlid-1-20260909-085000.log").toFile();
        try (FileWriter writer = new FileWriter(logFile)) {
            for (int i = 1; i <= 1500; i++) {
                writer.write("Line " + i + "\n");
            }
        }

        List<String> lines = loggingService.readRecentLines(logFile, 1000);
        assertEquals(1000, lines.size());
        // Reverse order check: newest (1500) should be first
        assertEquals("Line 1500", lines.get(0));
        assertEquals("Line 501", lines.get(999));
    }

    // Exception Scenario 1: Non-existent file returns empty list gracefully
    @Test
    void testExceptionScenario1_NonExistentFile() {
        File nonExistent = tempDir.resolve("missing.log").toFile();
        List<String> lines = loggingService.readRecentLines(nonExistent, 1000);
        assertNotNull(lines);
        assertTrue(lines.isEmpty());
    }

    // Exception Scenario 2: Null file returns empty list
    @Test
    void testExceptionScenario2_NullFile() {
        List<String> lines = loggingService.readRecentLines(null, 1000);
        assertNotNull(lines);
        assertTrue(lines.isEmpty());
    }

    // Exception Scenario 3: Empty file returns empty list
    @Test
    void testExceptionScenario3_EmptyFile() throws IOException {
        File emptyFile = tempDir.resolve("empty.log").toFile();
        assertTrue(emptyFile.createNewFile());

        List<String> lines = loggingService.readRecentLines(emptyFile, 1000);
        assertNotNull(lines);
        assertTrue(lines.isEmpty());
    }

    @Test
    void testMultipleSessionsDoNotOverwritePreviousLogs() throws InterruptedException {
        EquipmentLogSession session1 = loggingService.startSession(1L, EquipmentBrand.CONTROL_ID);
        String file1Name = session1.getLogFileName();
        loggingService.writeLog(1L, "INFO", "Message in session 1");
        loggingService.stopSession(1L);

        // Sleep to advance clock by 1 second so timestamp suffix differs
        Thread.sleep(1100);

        // Start session 2
        EquipmentLogSession session2 = loggingService.startSession(1L, EquipmentBrand.CONTROL_ID);
        String file2Name = session2.getLogFileName();
        loggingService.writeLog(1L, "INFO", "Message in session 2");
        loggingService.stopSession(1L);

        assertNotEquals(file1Name, file2Name);
        assertTrue(file1Name.startsWith("controlid-1-"));
        assertTrue(file2Name.startsWith("controlid-1-"));
    }

    @Test
    void testResolveLatestLogFilePrefersActiveOrLastSession() throws IOException {
        EquipmentLogSession session = loggingService.startSession(1L, EquipmentBrand.CONTROL_ID);
        File expectedFile = tempDir.resolve(session.getLogFileName() + ".log").toFile();
        assertTrue(expectedFile.createNewFile());

        File resolved = loggingService.resolveLatestLogFile(1L, "controlid");
        assertNotNull(resolved);
        assertEquals(expectedFile.getAbsolutePath(), resolved.getAbsolutePath());

        loggingService.stopSession(1L);

        // After stop, resolveLatestLogFile still correctly identifies the last session's file
        File resolvedAfterStop = loggingService.resolveLatestLogFile(1L, "controlid");
        assertNotNull(resolvedAfterStop);
        assertEquals(expectedFile.getAbsolutePath(), resolvedAfterStop.getAbsolutePath());
    }
}
