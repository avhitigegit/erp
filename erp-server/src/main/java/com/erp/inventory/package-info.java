/**
 * Inventory module.
 *
 * Covers: item master, stores (HO + site), goods received notes (GRN),
 * issue notes, stock transfers, adjustments, append-only stock ledger,
 * weighted-average cost valuation, reorder alerts.
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Inventory",
        allowedDependencies = {"platform::api"}
)
package com.erp.inventory;
