package com.erp.finance.infrastructure;

import com.erp.finance.domain.ExpenseCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, UUID> {

    List<ExpenseCategory> findByCompanyIdAndStatusOrderByNameAsc(UUID companyId, String status);

    Optional<ExpenseCategory> findByCompanyIdAndId(UUID companyId, UUID id);

    boolean existsByCompanyIdAndName(UUID companyId, String name);
}
