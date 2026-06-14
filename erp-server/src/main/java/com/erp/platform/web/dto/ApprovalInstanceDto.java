package com.erp.platform.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ApprovalInstanceDto(
        UUID    id,
        UUID    companyId,
        String  documentType,
        UUID    documentId,
        String  documentNumber,
        String  status,
        int     currentStep,
        BigDecimal amount,
        Instant createdAt,
        Instant completedAt,
        List<ApprovalActionDto> actions
) {}
