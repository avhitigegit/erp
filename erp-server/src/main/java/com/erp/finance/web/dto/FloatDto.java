package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FloatDto(
        UUID id,
        UUID companyId,
        UUID custodianUserId,
        String custodianName,
        BigDecimal floatLimit,
        BigDecimal currentBalance,
        String status,
        Instant createdAt,
        List<VoucherSummaryDto> pendingVouchers
) {}
