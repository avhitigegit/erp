package com.erp.platform.infrastructure;

import com.erp.platform.domain.ApprovalStep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApprovalStepRepository extends JpaRepository<ApprovalStep, UUID> {

    List<ApprovalStep> findByWorkflowIdOrderByStepOrderAsc(UUID workflowId);

    Optional<ApprovalStep> findByWorkflowIdAndStepOrder(UUID workflowId, Integer stepOrder);

    void deleteByWorkflowId(UUID workflowId);
}
