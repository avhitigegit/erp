package com.erp.platform.infrastructure;

import com.erp.platform.domain.ApprovalAction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ApprovalActionRepository extends JpaRepository<ApprovalAction, UUID> {

    List<ApprovalAction> findByInstanceIdOrderByStepOrderAsc(UUID instanceId);
}
