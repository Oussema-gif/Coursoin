package com.coursoin.hms.audit.repository;

import com.coursoin.hms.audit.domain.AuditLog;
import com.coursoin.hms.audit.domain.AuditOutcome;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository
        extends JpaRepository<AuditLog, Long> {
    default void record(Long actor, String action, String type, Long id) {
        save(AuditLog.create(actor, action, type, id, AuditOutcome.SUCCESS, null, null, null));
    }

    Page<AuditLog> findByActorUserIdOrderByOccurredAtDesc(
            Long actorUserId,
            Pageable pageable);

    Page<AuditLog> findByEntityTypeAndEntityIdOrderByOccurredAtDesc(
            String entityType,
            Long entityId,
            Pageable pageable);
}
