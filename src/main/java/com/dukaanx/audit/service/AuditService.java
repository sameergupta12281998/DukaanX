package com.dukaanx.audit.service;

import java.util.UUID;

public interface AuditService {
    void log(String action, String entityType, String entityId, String description);
    void log(UUID shopId, UUID userId, String username, String action,
             String entityType, String entityId, String description,
             String ipAddress, String userAgent, String requestId);
}
