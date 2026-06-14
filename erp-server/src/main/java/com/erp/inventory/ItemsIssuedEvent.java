package com.erp.inventory;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ItemsIssuedEvent(
        UUID issueId,
        UUID storeId,
        UUID projectSiteId,
        UUID companyId,
        List<IssuedLine> lines
) {
    public record IssuedLine(UUID itemId, BigDecimal qty, BigDecimal unitCost) {}
}
