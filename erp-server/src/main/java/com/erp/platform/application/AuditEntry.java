package com.erp.platform.application;

import java.util.UUID;

/**
 * Immutable value object passed to AuditService.log().
 * action values: CREATE, UPDATE, DELETE, APPROVE, REJECT, VOID
 */
public record AuditEntry(
        UUID companyId,
        String entityType,
        UUID entityId,
        String action,
        String beforeJson,
        String afterJson,
        UUID actorId,
        String actorUsername,
        String ipAddress
) {}
