package com.erp.finance.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "petty_cash_voucher", schema = "finance",
        indexes = {
            @Index(name = "idx_pcv_float",   columnList = "float_id"),
            @Index(name = "idx_pcv_company", columnList = "company_id")
        })
@Getter
@Setter
public class PettyCashVoucher {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "voucher_number", nullable = false, length = 50)
    private String voucherNumber;

    @Column(name = "float_id", nullable = false)
    private UUID floatId;

    @Column(name = "voucher_date", nullable = false)
    private LocalDate voucherDate;

    @Column(nullable = false, length = 200)
    private String payee;

    @Column(name = "category_id")
    private UUID categoryId;

    @Column(name = "project_site_id")
    private UUID projectSiteId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "receipt_attachment_id")
    private UUID receiptAttachmentId;

    @Column(nullable = false, length = 30)
    private String status = "pending_approval";

    @Column(name = "approval_instance_id")
    private UUID approvalInstanceId;

    @Column(name = "journal_entry_id")
    private UUID journalEntryId;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
