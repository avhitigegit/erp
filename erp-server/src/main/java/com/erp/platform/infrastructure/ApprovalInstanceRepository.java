package com.erp.platform.infrastructure;

import com.erp.platform.domain.ApprovalInstance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApprovalInstanceRepository extends JpaRepository<ApprovalInstance, UUID> {

    Optional<ApprovalInstance> findByDocumentTypeAndDocumentId(String documentType, UUID documentId);

    List<ApprovalInstance> findByCompanyIdAndStatus(UUID companyId, String status);

    @Query(value = """
            SELECT DISTINCT ai.*
            FROM platform.approval_instance ai
            JOIN platform.approval_workflow aw
                ON aw.company_id = ai.company_id
                AND aw.document_type = ai.document_type
                AND aw.is_active = true
            JOIN platform.approval_step ast
                ON ast.workflow_id = aw.id
                AND ast.step_order = ai.current_step
            LEFT JOIN platform.user_role ur
                ON ur.role_id = ast.approver_role_id
            WHERE ai.status = 'pending'
            AND (ast.approver_user_id = :userId OR ur.user_id = :userId)
            """, nativeQuery = true)
    List<ApprovalInstance> findPendingForUser(@Param("userId") UUID userId);
}
