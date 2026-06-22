package com.erp.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record SupplierPaymentMadeEvent(
        UUID paymentId,
        String paymentNumber,
        UUID supplierId,
        UUID companyId,
        BigDecimal totalAmount,
        String paymentMethod,
        LocalDate paymentDate
) {}
