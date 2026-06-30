package com.dukaanx.audit.repository;

import com.dukaanx.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Page<AuditLog> findByShopId(UUID shopId, Pageable pageable);

    Page<AuditLog> findByShopIdAndAction(UUID shopId, String action, Pageable pageable);

    Page<AuditLog> findByShopIdAndCreatedAtBetween(UUID shopId, Instant from, Instant to, Pageable pageable);

    Page<AuditLog> findByUserId(UUID userId, Pageable pageable);
}
