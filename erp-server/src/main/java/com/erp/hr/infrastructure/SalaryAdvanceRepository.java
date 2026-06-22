package com.erp.hr.infrastructure;

import com.erp.hr.domain.SalaryAdvance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SalaryAdvanceRepository extends JpaRepository<SalaryAdvance, UUID> {

    Page<SalaryAdvance> findByCompanyIdOrderByCreatedAtDesc(UUID companyId, Pageable pageable);

    List<SalaryAdvance> findByEmployeeIdAndStatus(UUID employeeId, String status);

    Optional<SalaryAdvance> findByCompanyIdAndId(UUID companyId, UUID id);

    Optional<SalaryAdvance> findByApprovalInstanceId(UUID approvalInstanceId);

    @Query("""
            SELECT COALESCE(SUM(sa.outstandingBalance), 0) FROM SalaryAdvance sa
            WHERE sa.employeeId = :employeeId
              AND sa.status = 'approved'
              AND sa.outstandingBalance > 0
            """)
    BigDecimal totalOutstandingByEmployee(@Param("employeeId") UUID employeeId);

    @Query("""
            SELECT COALESCE(SUM(sa.monthlyDeduction), 0) FROM SalaryAdvance sa
            WHERE sa.employeeId = :employeeId
              AND sa.status = 'approved'
              AND sa.outstandingBalance > 0
            """)
    BigDecimal totalMonthlyDeductionByEmployee(@Param("employeeId") UUID employeeId);
}
