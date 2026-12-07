package com.controlaccess.services.hikvision;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class HikvisionSecurityContextManager {

    private final Map<Long, HikvisionSecurityContext> contexts = new ConcurrentHashMap<>();

    public HikvisionSecurityContext getContext(Long equipmentId) {
        return contexts.computeIfAbsent(equipmentId, HikvisionSecurityContext::new);
    }

    public void resetContext(Long equipmentId) {
        HikvisionSecurityContext ctx = contexts.get(equipmentId);
        if (ctx != null) {
            ctx.reset();
        }
    }

    public void clearAll() {
        contexts.clear();
    }
}
