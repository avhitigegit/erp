package com.erp.finance.infrastructure;

import com.erp.finance.domain.BudgetLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BudgetLineRepository extends JpaRepository<BudgetLine, UUID> {

    List<BudgetLine> findByBudgetIdOrderByMonthAsc(UUID budgetId);

    Optional<BudgetLine> findByBudgetIdAndMonth(UUID budgetId, int month);
}
