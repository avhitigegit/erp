package com.erp.hr.infrastructure;

import com.erp.hr.domain.Payslip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PayslipRepository extends JpaRepository<Payslip, UUID> {

    List<Payslip> findByPayrollRunId(UUID payrollRunId);

    Optional<Payslip> findByPayrollRunIdAndEmployeeId(UUID payrollRunId, UUID employeeId);

    void deleteByPayrollRunId(UUID payrollRunId);

    @Query("SELECT p FROM Payslip p WHERE p.payrollRun.id = :runId ORDER BY p.empName ASC")
    List<Payslip> findByRunIdOrderByName(@Param("runId") UUID runId);
}
