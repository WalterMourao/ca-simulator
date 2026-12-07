package com.controlaccess.models.hikvision;

import lombok.Builder;
import lombok.Data;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Data
@Builder
public class HikvisionSubscriptionSession {

    private final Long subscriptionId;
    private final Long equipmentId;
    private final String devIndex;
    private final String eventMode;
    private final String defenceMode;
    @Builder.Default
    private final Set<String> subscribedDevIndices = ConcurrentHashMap.newKeySet();
    private final ResponseBodyEmitter emitter;
    private final LocalDateTime createdAt;
    @Builder.Default
    private final AtomicBoolean active = new AtomicBoolean(true);

    public boolean isActive() {
        return active.get();
    }

    public synchronized boolean sendChunk(String chunk) {
        if (!isActive() || emitter == null) {
            return false;
        }
        try {
            emitter.send(chunk);
            return true;
        } catch (Exception e) {
            active.set(false);
            return false;
        }
    }

    public void close() {
        active.set(false);
        if (emitter != null) {
            try {
                emitter.complete();
            } catch (Exception ignored) {}
        }
    }
}
