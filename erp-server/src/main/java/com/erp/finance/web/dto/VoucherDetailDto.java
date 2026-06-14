package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record VoucherDetailDto(
        UUID id,
        UUID companyId,
        String voucherNumber,
        UUID floatId,
        LocalDate voucherDate,
        String payee,
        UUID categoryId,
        UUID projectSiteId,
        BigDecimal amount,
        String description,
        UUID receiptAttachmentId,
        String status,
        UUID approvalInstanceId,
        UUID journalEntryId,
        UUID createdBy,
        Instant createdAt
) {}
