/**
 * Finance module.
 *
 * Covers: chart of accounts, auto-posting journals, financial periods,
 * petty cash floats and vouchers, supplier payables and payments,
 * cash/bank book, budgets, project/site cost tagging.
 *
 * Double-entry bookkeeping under the hood from day one.
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Finance",
        allowedDependencies = {"platform::api", "inventory::api", "inventory", "procurement", "hr::api"}
)
package com.erp.finance;
