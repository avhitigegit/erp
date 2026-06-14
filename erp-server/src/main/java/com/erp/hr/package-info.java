/**
 * HR module.
 *
 * Covers: employee registry (permanent/contract/casual-daily),
 * attendance, leave management, salary advances, payroll engine
 * (monthly salaried + daily-wage from attendance), EPF/ETF,
 * payslip PDF generation, bank transfer export, payroll locking.
 *
 * Each payroll run publishes PayrollRunPosted → Finance posts salary journal.
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "HR",
        allowedDependencies = {"platform::api"}
)
package com.erp.hr;
