package com.erp.finance.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record JournalEntryDto(
        UUID id,
        UUID companyId,
        String entryNumber,
        LocalDate entryDate,
        String sourceType,
        UUID sourceId,
        String description,
        UUID periodId,
        UUID postedBy,
        Instant postedAt,
        boolean isReversed,
        UUID reversalOf,
        List<JournalLineDto> lines
) {}
