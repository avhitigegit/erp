package com.erp.hr.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "payslip", schema = "hr")
@Getter
@Setter
public class Payslip {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payroll_run_id", nullable = false)
    private PayrollRun payrollRun;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "emp_number", length = 30)
    private String empNumber;

    @Column(name = "emp_name", length = 200)
    private String empName;

    @Column(name = "period_year", nullable = false)
    private int periodYear;

    @Column(name = "period_month", nullable = false)
    private int periodMonth;

    @Column(name = "days_worked", precision = 5, scale = 1)
    private BigDecimal daysWorked = BigDecimal.ZERO;

    @Column(name = "ot_hours", precision = 5, scale = 2)
    private BigDecimal otHours = BigDecimal.ZERO;

    @Column(name = "gross_salary", nullable = false, precision = 15, scale = 2)
    private BigDecimal grossSalary = BigDecimal.ZERO;

    @Column(name = "total_deductions", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalDeductions = BigDecimal.ZERO;

    @Column(name = "net_salary", nullable = false, precision = 15, scale = 2)
    private BigDecimal netSalary = BigDecimal.ZERO;

    @Column(name = "epf_employee", precision = 15, scale = 2)
    private BigDecimal epfEmployee = BigDecimal.ZERO;

    @Column(name = "epf_employer", precision = 15, scale = 2)
    private BigDecimal epfEmployer = BigDecimal.ZERO;

    @Column(name = "etf", precision = 15, scale = 2)
    private BigDecimal etf = BigDecimal.ZERO;

    @Column(name = "advance_deduction", precision = 15, scale = 2)
    private BigDecimal advanceDeduction = BigDecimal.ZERO;

    @Column(name = "bank_name", length = 100)
    private String bankName;

    @Column(length = 100)
    private String branch;

    @Column(name = "account_number", length = 50)
    private String accountNumber;

    @OneToMany(mappedBy = "payslip", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    private List<PayslipLine> lines = new ArrayList<>();
}
