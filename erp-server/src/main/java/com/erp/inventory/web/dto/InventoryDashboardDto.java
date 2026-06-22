package com.erp.inventory.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record InventoryDashboardDto(
        BigDecimal totalStockValue,
        long totalStockItems,
        long zeroStockItems,
        List<StoreStockRow> stockByStore
) {
    public record StoreStockRow(String storeName, long itemCount, BigDecimal totalValue) {}
}
