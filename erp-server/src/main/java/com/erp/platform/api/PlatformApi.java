package com.erp.platform.api;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Public API for the platform module.
 * This is the ONLY way other modules may interact with platform — no cross-module entity access.
 */
public interface PlatformApi {

    UUID getCurrentCompanyId();

    UUID getCurrentUserId();

    boolean currentUserHasPermission(String module, String action);

    /** Returns the project/site dimension record. Implemented in Step 6. */
    ProjectSiteDto getProjectSite(UUID id);

    /** Returns the next formatted document number (e.g. "PR-2026-0001"). Implemented in Step 6. */
    String nextDocumentNumber(String docType);

    /** Overload for use in event listeners where there is no security context. */
    String nextDocumentNumber(String docType, UUID companyId);

    /**
     * Starts an approval workflow instance for the given document.
     * Returns the new ApprovalInstance id so the caller can store it.
     */
    UUID initiateApproval(String documentType, UUID documentId, String documentNumber, BigDecimal amount);

    /** Returns the configured direct purchase threshold (amount above which a PR+PO flow is required). */
    BigDecimal getDirectPurchaseThreshold();

    /** EPF employee contribution rate as a percentage (e.g. 8.0 for 8%). */
    double getEpfEmployeeRate();

    /** EPF employer contribution rate as a percentage (e.g. 12.0 for 12%). */
    double getEpfEmployerRate();

    /** ETF employer contribution rate as a percentage (e.g. 3.0 for 3%). */
    double getEtfRate();
}
