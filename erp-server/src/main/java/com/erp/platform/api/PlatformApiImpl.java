package com.erp.platform.api;

import com.erp.platform.application.AppSettingService;
import com.erp.platform.application.ApprovalService;
import com.erp.platform.application.CurrentUser;
import com.erp.platform.application.DocumentSequenceService;
import com.erp.platform.application.ProjectSiteService;
import com.erp.platform.web.dto.InitiateApprovalRequest;
import com.erp.platform.web.dto.ProjectSiteResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class PlatformApiImpl implements PlatformApi {

    private final CurrentUser currentUser;
    private final ProjectSiteService projectSiteService;
    private final DocumentSequenceService documentSequenceService;
    private final ApprovalService approvalService;
    private final AppSettingService appSettingService;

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
        ProjectSiteResponse r = projectSiteService.get(id);
        return new ProjectSiteDto(r.id(), r.companyId(), r.code(), r.name(), r.type(), r.status());
    }

    @Override
    public String nextDocumentNumber(String docType) {
        return documentSequenceService.nextNumber(docType);
    }

    @Override
    public String nextDocumentNumber(String docType, UUID companyId) {
        return documentSequenceService.nextNumber(docType, companyId);
    }

    @Override
    public UUID initiateApproval(String documentType, UUID documentId,
                                  String documentNumber, BigDecimal amount) {
        var request = new InitiateApprovalRequest(
                documentType, documentId, documentNumber, amount, currentUser.getUserId());
        return approvalService.initiateApproval(request).id();
    }

    @Override
    public BigDecimal getDirectPurchaseThreshold() {
        return BigDecimal.valueOf(appSettingService.getDirectPurchaseThreshold());
    }

    @Override
    public double getEpfEmployeeRate() {
        return appSettingService.getEpfEmployeeRate();
    }

    @Override
    public double getEpfEmployerRate() {
        return appSettingService.getEpfEmployerRate();
    }

    @Override
    public double getEtfRate() {
        return appSettingService.getEtfRate();
    }
}
