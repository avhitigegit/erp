/**
 * Procurement module — flagship module.
 *
 * Covers: supplier registry, purchase requisitions (PR), quotation
 * management (RFQ), quotation comparison, purchase orders (PO),
 * cash/credit payment terms.
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Procurement",
        allowedDependencies = {"platform::api", "inventory::api"}
)
package com.erp.procurement;
