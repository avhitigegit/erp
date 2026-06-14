package com.erp.inventory.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record IssueNoteDetailDto(
        UUID id,
        UUID companyId,
        String issueNumber,
        UUID storeId,
        String issuedToType,
        UUID issuedToId,
        String issuedToLabel,
        String purpose,
        LocalDate issuedDate,
        String status,
        Instant createdAt,
        Instant updatedAt,
        List<IssueNoteLineDto> lines
) {}
