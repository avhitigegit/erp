package com.erp.procurement.web.dto;

import java.util.List;
import java.util.UUID;

public record QuotationComparisonDto(
        UUID requisitionId,
        String prNumber,
        List<ComparisonLineDto> lines
) {}
