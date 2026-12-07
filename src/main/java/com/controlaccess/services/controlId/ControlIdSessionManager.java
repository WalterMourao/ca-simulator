package com.controlaccess.services.controlId;

import org.springframework.stereotype.Service;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ControlIdSessionManager {

    // Maps session UUID to equipment ID
    private final ConcurrentHashMap<String, Long> activeSessions = new ConcurrentHashMap<>();

    /**
     * Creates a new session for the given equipment ID.
     * @param equipmentId The equipment ID
     * @return The generated session UUID
     */
    public String createSession(Long equipmentId) {
        String session = UUID.randomUUID().toString();
        activeSessions.put(session, equipmentId);
        return session;
    }

    /**
     * Validates if the given session is active and belongs to the given equipment ID.
     * @param session The session UUID
     * @param equipmentId The equipment ID
     * @return true if valid, false otherwise
     */
    public boolean isValidSession(String session, Long equipmentId) {
        if (session == null || equipmentId == null) {
            return false;
        }
        return equipmentId.equals(activeSessions.get(session));
    }

    /**
     * Invalidates a session.
     * @param session The session UUID to invalidate
     * @param equipmentId The equipment ID for validation before removal
     * @return true if successfully removed, false if it didn't exist or mismatched
     */
    public boolean invalidateSession(String session, Long equipmentId) {
        if (isValidSession(session, equipmentId)) {
            activeSessions.remove(session);
            return true;
        }
        return false;
    }

    /**
     * Clear all sessions (useful for tests or hard resets).
     */
    public void clearAllSessions() {
        activeSessions.clear();
    }
}
