package com.erp.platform.api;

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
}
