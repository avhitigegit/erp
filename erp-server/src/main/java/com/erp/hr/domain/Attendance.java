package com.erp.hr.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "attendance", schema = "hr",
        indexes = {
            @Index(name = "idx_att_company",  columnList = "company_id"),
            @Index(name = "idx_att_employee", columnList = "employee_id"),
            @Index(name = "idx_att_date",     columnList = "attendance_date")
        })
@Getter
@Setter
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "in_time")
    private LocalTime inTime;

    @Column(name = "out_time")
    private LocalTime outTime;

    @Column(name = "overtime_hours", nullable = false, precision = 4, scale = 2)
    private BigDecimal overtimeHours = BigDecimal.ZERO;

    @Column(name = "entered_by")
    private UUID enteredBy;

    @Column(length = 20)
    private String source = "manual";

    @Column(length = 200)
    private String notes;
}
