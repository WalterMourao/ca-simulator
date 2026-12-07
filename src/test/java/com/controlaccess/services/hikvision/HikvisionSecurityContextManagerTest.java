package com.controlaccess.services.hikvision;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class HikvisionSecurityContextManagerTest {

    private HikvisionSecurityContextManager manager;

    @BeforeEach
    void setUp() {
        manager = new HikvisionSecurityContextManager();
    }

    @Test
    void shouldTrackInitialAttempts() {
        HikvisionSecurityContext ctx = manager.getContext(1L);
        assertFalse(ctx.isLocked());
        assertEquals(5, ctx.getRemainingAttempts());
        assertEquals(0, ctx.getRemainingLockTimeSeconds());
    }

    @Test
    void shouldDecrementAttemptsOnFailureAndLockWhenReachingZero() {
        HikvisionSecurityContext ctx = manager.getContext(1L);

        ctx.recordFailure();
        assertEquals(4, ctx.getRemainingAttempts());
        assertFalse(ctx.isLocked());

        ctx.recordFailure();
        ctx.recordFailure();
        ctx.recordFailure();
        assertEquals(1, ctx.getRemainingAttempts());
        assertFalse(ctx.isLocked());

        // 5th failure -> triggers lock
        ctx.recordFailure();
        assertTrue(ctx.isLocked());
        assertEquals(0, ctx.getRemainingAttempts());
        assertTrue(ctx.getRemainingLockTimeSeconds() > 0 && ctx.getRemainingLockTimeSeconds() <= 30);
    }

    @Test
    void shouldResetAttemptsOnSuccess() {
        HikvisionSecurityContext ctx = manager.getContext(1L);
        ctx.recordFailure();
        ctx.recordFailure();
        assertEquals(3, ctx.getRemainingAttempts());

        ctx.recordSuccess();
        assertEquals(5, ctx.getRemainingAttempts());
        assertFalse(ctx.isLocked());
    }
}
