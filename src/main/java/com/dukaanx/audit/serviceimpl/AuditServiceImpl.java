package com.dukaanx.audit.serviceimpl;

import com.dukaanx.audit.entity.AuditLog;
import com.dukaanx.audit.repository.AuditLogRepository;
import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;

    @Async
    @Override
    public void log(String action, String entityType, String entityId, String description) {
        try {
            UUID shopId = null;
            UUID userId = null;
            String username = "system";

            try {
                shopId = SecurityUtils.getCurrentShopId();
                userId = SecurityUtils.getCurrentUserId();
                username = SecurityUtils.getCurrentUsername();
            } catch (Exception ignored) {}

            AuditLog auditLog = AuditLog.builder()
                    .shopId(shopId)
                    .userId(userId)
                    .username(username)
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .description(description)
                    .requestId(MDC.get("requestId"))
                    .build();

            auditLogRepository.save(auditLog);
        } catch (Exception ex) {
            log.error("Failed to save audit log: {}", ex.getMessage());
        }
    }

    @Async
    @Override
    public void log(UUID shopId, UUID userId, String username, String action,
                    String entityType, String entityId, String description,
                    String ipAddress, String userAgent, String requestId) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .shopId(shopId)
                    .userId(userId)
                    .username(username)
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .description(description)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .requestId(requestId)
                    .build();

            auditLogRepository.save(auditLog);
        } catch (Exception ex) {
            log.error("Failed to save audit log: {}", ex.getMessage());
        }
    }
}
