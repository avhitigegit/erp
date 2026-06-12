package com.erp.platform.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "approval_step", schema = "platform",
        indexes = @Index(name = "idx_approval_step_workflow", columnList = "workflow_id"))
@Getter
@Setter
public class ApprovalStep {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "workflow_id", nullable = false)
    private UUID workflowId;

    @Column(name = "step_order", nullable = false)
    private Integer stepOrder;

    @Column(nullable = false)
    private String label;

    @Column(name = "approver_role_id")
    private UUID approverRoleId;

    @Column(name = "approver_user_id")
    private UUID approverUserId;

    @Column(name = "min_amount", precision = 15, scale = 2)
    private BigDecimal minAmount;

    @Column(name = "max_amount", precision = 15, scale = 2)
    private BigDecimal maxAmount;
}
