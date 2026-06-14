package com.erp.inventory.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record IssueNoteSummaryDto(
        UUID id,
        String issueNumber,
        UUID storeId,
        String issuedToType,
        String issuedToLabel,
        LocalDate issuedDate,
        String status,
        Instant createdAt
) {}
