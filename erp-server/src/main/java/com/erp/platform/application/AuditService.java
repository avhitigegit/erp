package com.erp.platform.application;

import com.erp.platform.domain.AuditLog;
import com.erp.platform.infrastructure.AuditLogRepository;
import com.erp.platform.api.HasPermission;
import com.erp.platform.web.dto.AuditLogDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final CurrentUser        currentUser;

    /**
     * Persists an audit log entry. Runs in its own transaction so the entry
     * is committed even if the calling transaction rolls back.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(AuditEntry entry) {
        AuditLog log = new AuditLog();
        log.setCompanyId(entry.companyId());
        log.setEntityType(entry.entityType());
        log.setEntityId(entry.entityId());
        log.setAction(entry.action());
        log.setBeforeJson(entry.beforeJson());
        log.setAfterJson(entry.afterJson());
        log.setActorId(entry.actorId());
        log.setActorUsername(entry.actorUsername());
        log.setIpAddress(entry.ipAddress());
        log.setOccurredAt(Instant.now());
        auditLogRepository.save(log);
    }

    @HasPermission("platform:view_audit_log")
    @Transactional(readOnly = true)
    public Page<AuditLogDto> query(
            String entityType, UUID entityId, UUID actorId,
            Instant from, Instant to, Pageable pageable) {

        UUID companyId = currentUser.getCompanyId();

        Specification<AuditLog> spec = (r, q, cb) -> cb.equal(r.get("companyId"), companyId);

        if (entityType != null && !entityType.isBlank()) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("entityType"), entityType));
        }
        if (entityId != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("entityId"), entityId));
        }
        if (actorId != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("actorId"), actorId));
        }
        if (from != null) {
            spec = spec.and((r, q, cb) -> cb.greaterThanOrEqualTo(r.get("occurredAt"), from));
        }
        if (to != null) {
            spec = spec.and((r, q, cb) -> cb.lessThanOrEqualTo(r.get("occurredAt"), to));
        }

        return auditLogRepository.findAll(spec, pageable).map(this::toDto);
    }

    private AuditLogDto toDto(AuditLog a) {
        return new AuditLogDto(
                a.getId(), a.getCompanyId(), a.getEntityType(), a.getEntityId(),
                a.getAction(), a.getBeforeJson(), a.getAfterJson(),
                a.getActorId(), a.getActorUsername(), a.getIpAddress(), a.getOccurredAt());
    }
}
