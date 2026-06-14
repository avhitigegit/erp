package com.erp.procurement.domain;

import com.erp.platform.api.AuditEntityListener;
import com.erp.platform.api.Audited;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Audited
@Entity
@EntityListeners(AuditEntityListener.class)
@Table(name = "purchase_requisition", schema = "procurement",
        indexes = {
            @Index(name = "idx_pr_company",      columnList = "company_id"),
            @Index(name = "idx_pr_requester",    columnList = "requester_id"),
            @Index(name = "idx_pr_project_site", columnList = "project_site_id"),
            @Index(name = "idx_pr_status",       columnList = "status")
        })
@Getter
@Setter
public class PurchaseRequisition {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "pr_number", nullable = false, length = 50)
    private String prNumber;

    @Column(name = "requester_id", nullable = false)
    private UUID requesterId;

    @Column(name = "project_site_id")
    private UUID projectSiteId;

    @Column(name = "needed_by", nullable = false)
    private LocalDate neededBy;

    @Column(nullable = false)
    private String purpose;

    @Column(nullable = false, length = 30)
    private String status = "draft";

    @Column(name = "approval_instance_id")
    private UUID approvalInstanceId;

    private String notes;

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    @OneToMany(mappedBy = "requisition", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    private List<PurchaseRequisitionLine> lines = new ArrayList<>();
}
