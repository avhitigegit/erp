package com.erp.platform.api;

import java.time.Instant;
import java.util.UUID;

public record ApprovalCompletedEvent(
        String documentType,
        UUID   documentId,
        UUID   instanceId,
        String finalDecision,
        Instant completedAt
) {}
