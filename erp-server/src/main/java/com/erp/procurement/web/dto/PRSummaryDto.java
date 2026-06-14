package com.erp.procurement.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record PRSummaryDto(
        UUID id,
        String prNumber,
        UUID requesterId,
        UUID projectSiteId,
        LocalDate neededBy,
        String purpose,
        String status,
        Instant createdAt
) {}
