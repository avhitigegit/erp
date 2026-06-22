package com.erp.hr.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "leave_request", schema = "hr",
        indexes = {
            @Index(name = "idx_lr_employee", columnList = "employee_id"),
            @Index(name = "idx_lr_status",   columnList = "status")
        })
@Getter
@Setter
public class LeaveRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "request_number", nullable = false, length = 30)
    private String requestNumber;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "leave_type_id", nullable = false)
    private UUID leaveTypeId;

    @Column(name = "from_date", nullable = false)
    private LocalDate fromDate;

    @Column(name = "to_date", nullable = false)
    private LocalDate toDate;

    @Column(name = "days_requested", nullable = false, precision = 5, scale = 1)
    private BigDecimal daysRequested;

    @Column(columnDefinition = "text")
    private String reason;

    @Column(nullable = false, length = 20)
    private String status = "pending_approval";

    @Column(name = "approval_instance_id")
    private UUID approvalInstanceId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
