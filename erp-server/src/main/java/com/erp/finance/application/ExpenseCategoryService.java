package com.erp.finance.application;

import com.erp.finance.domain.ExpenseCategory;
import com.erp.finance.infrastructure.ExpenseCategoryRepository;
import com.erp.finance.web.dto.CreateExpenseCategoryRequest;
import com.erp.finance.web.dto.ExpenseCategoryDto;
import com.erp.finance.web.dto.UpdateExpenseCategoryRequest;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ExpenseCategoryService {

    private final ExpenseCategoryRepository categoryRepository;
    private final PlatformApi platformApi;

    @HasPermission("finance:view_ledger")
    @Transactional(readOnly = true)
    public List<ExpenseCategoryDto> listActive() {
        UUID companyId = platformApi.getCurrentCompanyId();
        return categoryRepository.findByCompanyIdAndStatusOrderByNameAsc(companyId, "active")
                .stream().map(this::toDto).toList();
    }

    @HasPermission("finance:view_ledger")
    @Transactional
    public ExpenseCategoryDto create(CreateExpenseCategoryRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        if (categoryRepository.existsByCompanyIdAndName(companyId, request.name())) {
            throw new IllegalArgumentException("Expense category already exists: " + request.name());
        }
        ExpenseCategory cat = new ExpenseCategory();
        cat.setCompanyId(companyId);
        cat.setName(request.name());
        cat.setDefaultAccountId(request.defaultAccountId());
        return toDto(categoryRepository.save(cat));
    }

    @HasPermission("finance:view_ledger")
    @Transactional
    public ExpenseCategoryDto update(UUID id, UpdateExpenseCategoryRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        ExpenseCategory cat = findOwned(id, companyId);
        cat.setName(request.name());
        cat.setDefaultAccountId(request.defaultAccountId());
        return toDto(categoryRepository.save(cat));
    }

    @HasPermission("finance:view_ledger")
    @Transactional
    public void delete(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        ExpenseCategory cat = findOwned(id, companyId);
        cat.setStatus("inactive");
        categoryRepository.save(cat);
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private ExpenseCategory findOwned(UUID id, UUID companyId) {
        return categoryRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Expense category not found: " + id));
    }

    private ExpenseCategoryDto toDto(ExpenseCategory c) {
        return new ExpenseCategoryDto(c.getId(), c.getCompanyId(), c.getName(),
                c.getDefaultAccountId(), c.getStatus());
    }
}
