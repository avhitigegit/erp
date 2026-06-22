package com.erp.hr.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "salary_advance", schema = "hr",
        indexes = {
            @Index(name = "idx_adv_employee", columnList = "employee_id"),
            @Index(name = "idx_adv_status",   columnList = "status")
        })
@Getter
@Setter
public class SalaryAdvance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "request_date", nullable = false)
    private LocalDate requestDate;

    @Column(columnDefinition = "text")
    private String reason;

    @Column(nullable = false, length = 20)
    private String status = "pending_approval";

    @Column(name = "approval_instance_id")
    private UUID approvalInstanceId;

    @Column(name = "outstanding_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal outstandingBalance = BigDecimal.ZERO;

    @Column(name = "monthly_deduction", precision = 15, scale = 2)
    private BigDecimal monthlyDeduction;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
