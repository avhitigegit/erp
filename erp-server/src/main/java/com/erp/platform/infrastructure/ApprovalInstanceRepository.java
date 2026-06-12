package com.erp.platform.infrastructure;

import com.erp.platform.domain.ApprovalInstance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApprovalInstanceRepository extends JpaRepository<ApprovalInstance, UUID> {

    Optional<ApprovalInstance> findByDocumentTypeAndDocumentId(String documentType, UUID documentId);

    List<ApprovalInstance> findByCompanyIdAndStatus(UUID companyId, String status);
}
