package com.erp.finance.api;

import java.util.UUID;

public record FinancialPeriodDto(UUID id, UUID companyId, int year, int month, String status) {}
