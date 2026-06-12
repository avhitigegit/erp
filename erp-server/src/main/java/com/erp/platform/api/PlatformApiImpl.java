package com.erp.platform.api;

import com.erp.platform.application.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class PlatformApiImpl implements PlatformApi {

    private final CurrentUser currentUser;

    @Override
    public UUID getCurrentCompanyId() {
        return currentUser.getCompanyId();
    }

    @Override
    public UUID getCurrentUserId() {
        return currentUser.getUserId();
    }

    @Override
    public boolean currentUserHasPermission(String module, String action) {
        return currentUser.hasPermission(module, action);
    }

    @Override
    public ProjectSiteDto getProjectSite(UUID id) {
        // Implemented in Step 6 (ProjectSiteService)
        throw new UnsupportedOperationException("getProjectSite not yet implemented");
    }

    @Override
    public String nextDocumentNumber(String docType) {
        // Implemented in Step 6 (DocumentSequenceService)
        throw new UnsupportedOperationException("nextDocumentNumber not yet implemented");
    }
}
