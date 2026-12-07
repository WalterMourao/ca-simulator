package com.controlaccess.services.hikvision;

import lombok.Data;

import java.time.Instant;

@Data
public class HikvisionSecurityContext {

    private final Long equipmentId;
    private int failedAttempts = 0;
    private int maxRetryTimes = 5;
    private int lockDurationSeconds = 30;
    private Instant lockedUntil;

    public HikvisionSecurityContext(Long equipmentId) {
        this.equipmentId = equipmentId;
    }

    public synchronized boolean isLocked() {
        if (lockedUntil == null) {
            return false;
        }
        if (Instant.now().isAfter(lockedUntil)) {
            // Lock expired
            lockedUntil = null;
            failedAttempts = 0;
            return false;
        }
        return true;
    }

    public synchronized int getRemainingLockTimeSeconds() {
        if (!isLocked()) {
            return 0;
        }
        long diff = lockedUntil.getEpochSecond() - Instant.now().getEpochSecond();
        return (int) Math.max(0, diff);
    }

    public synchronized int getRemainingAttempts() {
        if (isLocked()) {
            return 0;
        }
        return Math.max(0, maxRetryTimes - failedAttempts);
    }

    public synchronized void recordFailure() {
        if (isLocked()) {
            return;
        }
        failedAttempts++;
        if (failedAttempts >= maxRetryTimes) {
            lockedUntil = Instant.now().plusSeconds(lockDurationSeconds);
        }
    }

    public synchronized void recordSuccess() {
        failedAttempts = 0;
        lockedUntil = null;
    }

    public synchronized void reset() {
        failedAttempts = 0;
        lockedUntil = null;
    }
}
