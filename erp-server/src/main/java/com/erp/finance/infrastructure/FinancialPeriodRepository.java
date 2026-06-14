package com.erp.finance.infrastructure;

import com.erp.finance.domain.FinancialPeriod;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FinancialPeriodRepository extends JpaRepository<FinancialPeriod, UUID> {

    Optional<FinancialPeriod> findByCompanyIdAndYearAndMonth(UUID companyId, int year, int month);

    List<FinancialPeriod> findByCompanyIdOrderByYearDescMonthDesc(UUID companyId);
}
