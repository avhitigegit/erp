package com.erp.finance.infrastructure;

import com.erp.finance.domain.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BudgetRepository extends JpaRepository<Budget, UUID> {

    List<Budget> findByCompanyIdAndYearOrderByCategoryId(UUID companyId, int year);

    Optional<Budget> findByCompanyIdAndId(UUID companyId, UUID id);

    Optional<Budget> findByCompanyIdAndYearAndCategoryIdAndProjectSiteId(
            UUID companyId, int year, UUID categoryId, UUID projectSiteId);
}
