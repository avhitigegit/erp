package com.erp.platform.web.dto;

import java.time.Instant;
import java.util.UUID;

public record ApprovalActionDto(
        UUID    id,
        UUID    instanceId,
        int     stepOrder,
        UUID    actorId,
        String  actorName,
        String  decision,
        String  comment,
        Instant decidedAt
) {}
