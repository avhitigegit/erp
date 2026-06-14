package com.erp.procurement.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PRDetailDto(
        UUID id,
        UUID companyId,
        String prNumber,
        UUID requesterId,
        UUID projectSiteId,
        LocalDate neededBy,
        String purpose,
        String status,
        UUID approvalInstanceId,
        String notes,
        Instant createdAt,
        Instant updatedAt,
        List<PRLineDetailDto> lines
) {}
