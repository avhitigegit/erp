package com.erp.platform.web.dto;

import java.time.Instant;
import java.util.UUID;

public record AuditLogDto(
        UUID id,
        UUID companyId,
        String entityType,
        UUID entityId,
        String action,
        String beforeJson,
        String afterJson,
        UUID actorId,
        String actorUsername,
        String ipAddress,
        Instant occurredAt
) {}
