package com.erp.procurement;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Public port for finance module to update a supplier's outstanding balance
 * after a payment is recorded. Implemented by SupplierService.
 */
public interface SupplierBalancePort {

    void updateOutstandingBalance(UUID supplierId, BigDecimal delta);
}
