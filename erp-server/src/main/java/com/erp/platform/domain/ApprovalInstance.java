package com.erp.platform.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "approval_instance", schema = "platform",
        indexes = {
                @Index(name = "idx_approval_instance_doc",    columnList = "document_type,document_id"),
                @Index(name = "idx_approval_instance_status", columnList = "status")
        })
@Getter
@Setter
public class ApprovalInstance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "document_type", nullable = false)
    private String documentType;

    @Column(name = "document_id", nullable = false)
    private UUID documentId;

    @Column(name = "document_number")
    private String documentNumber;

    @Column(name = "current_step", nullable = false)
    private Integer currentStep = 1;

    @Column(nullable = false)
    private String status;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(precision = 15, scale = 2)
    private java.math.BigDecimal amount;

    @Column(name = "completed_at")
    private Instant completedAt;
}
