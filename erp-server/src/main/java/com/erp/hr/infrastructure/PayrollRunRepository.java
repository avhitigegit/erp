package com.erp.hr.infrastructure;

import com.erp.hr.domain.PayrollRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PayrollRunRepository extends JpaRepository<PayrollRun, UUID> {

    List<PayrollRun> findByCompanyIdOrderByPeriodYearDescPeriodMonthDesc(UUID companyId);

    List<PayrollRun> findByCompanyIdAndPeriodYearAndPeriodMonth(UUID companyId, int year, int month);

    Optional<PayrollRun> findByCompanyIdAndId(UUID companyId, UUID id);

    boolean existsByCompanyIdAndPeriodYearAndPeriodMonthAndRunType(
            UUID companyId, int year, int month, String runType);
}
