package com.erp.platform.infrastructure;

import com.erp.platform.domain.ApprovalStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ApprovalStepRepository extends JpaRepository<ApprovalStep, UUID> {

    List<ApprovalStep> findByWorkflowIdOrderByStepOrderAsc(UUID workflowId);
}
