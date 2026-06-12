package com.erp.platform.infrastructure;

import com.erp.platform.domain.ApprovalWorkflow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ApprovalWorkflowRepository extends JpaRepository<ApprovalWorkflow, UUID> {

    Optional<ApprovalWorkflow> findByCompanyIdAndDocumentTypeAndIsActive(
            UUID companyId, String documentType, boolean isActive);
}
