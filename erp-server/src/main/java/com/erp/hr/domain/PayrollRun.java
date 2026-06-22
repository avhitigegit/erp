package com.erp.hr.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payroll_run", schema = "hr",
        indexes = {
            @Index(name = "idx_payroll_run_company", columnList = "company_id"),
            @Index(name = "idx_payroll_run_period",  columnList = "period_year,period_month")
        })
@Getter
@Setter
public class PayrollRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "run_number", nullable = false, length = 30)
    private String runNumber;

    @Column(name = "period_year", nullable = false)
    private int periodYear;

    @Column(name = "period_month", nullable = false)
    private int periodMonth;

    @Column(name = "run_type", nullable = false, length = 20)
    private String runType;

    @Column(nullable = false, length = 20)
    private String status = "draft";

    @Column(name = "total_gross", precision = 15, scale = 2)
    private BigDecimal totalGross;

    @Column(name = "total_net", precision = 15, scale = 2)
    private BigDecimal totalNet;

    @Column(name = "total_epf_employee", precision = 15, scale = 2)
    private BigDecimal totalEpfEmployee;

    @Column(name = "total_epf_employer", precision = 15, scale = 2)
    private BigDecimal totalEpfEmployer;

    @Column(name = "total_etf", precision = 15, scale = 2)
    private BigDecimal totalEtf;

    @Column(name = "total_advance_deduction", precision = 15, scale = 2)
    private BigDecimal totalAdvanceDeduction = BigDecimal.ZERO;

    @Column(name = "journal_entry_id")
    private UUID journalEntryId;

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "posted_at")
    private Instant postedAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
