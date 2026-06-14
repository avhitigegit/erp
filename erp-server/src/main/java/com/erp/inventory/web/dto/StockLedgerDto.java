package com.erp.inventory.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockLedgerDto(
        UUID id,
        UUID itemId,
        UUID storeId,
        Instant transactionDate,
        String docType,
        UUID docId,
        BigDecimal qtyIn,
        BigDecimal qtyOut,
        BigDecimal unitCost,
        BigDecimal runningBalance,
        BigDecimal runningAvgCost,
        String notes
) {}
