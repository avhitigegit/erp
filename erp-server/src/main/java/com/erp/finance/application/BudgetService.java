package com.erp.finance.application;

import com.erp.finance.domain.Budget;
import com.erp.finance.domain.BudgetLine;
import com.erp.finance.infrastructure.BudgetLineRepository;
import com.erp.finance.infrastructure.BudgetRepository;
import com.erp.finance.web.dto.*;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BudgetService {

    private final BudgetRepository     budgetRepository;
    private final BudgetLineRepository budgetLineRepository;
    private final EntityManager        entityManager;
    private final PlatformApi         platformApi;

    // ── Create budget ─────────────────────────────────────────────────────────

    @HasPermission("finance:manage_budgets")
    @Transactional
    public BudgetDto createBudget(CreateBudgetRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();

        // Check for duplicate
        budgetRepository.findByCompanyIdAndYearAndCategoryIdAndProjectSiteId(
                companyId, request.year(), request.categoryId(), request.projectSiteId())
                .ifPresent(b -> { throw new IllegalArgumentException(
                        "Budget already exists for year=" + request.year() +
                        " categoryId=" + request.categoryId()); });

        Budget budget = new Budget();
        budget.setCompanyId(companyId);
        budget.setYear(request.year());
        budget.setCategoryId(request.categoryId());
        budget.setProjectSiteId(request.projectSiteId());
        budget.setNotes(request.notes());

        for (CreateBudgetRequest.LineRequest lr : request.lines()) {
            BudgetLine line = new BudgetLine();
            line.setMonth(lr.month());
            line.setAmount(lr.amount());
            budget.getLines().add(line);
        }

        Budget saved = budgetRepository.save(budget);
        log.info("Budget created for company {} year {} category {}", companyId, request.year(), request.categoryId());
        return toDto(saved);
    }

    // ── List budgets ──────────────────────────────────────────────────────────

    @HasPermission("finance:manage_budgets")
    @Transactional(readOnly = true)
    public List<BudgetDto> listBudgets(int year) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return budgetRepository.findByCompanyIdAndYearOrderByCategoryId(companyId, year)
                .stream().map(this::toDto).toList();
    }

    // ── Update budget ─────────────────────────────────────────────────────────

    @HasPermission("finance:manage_budgets")
    @Transactional
    public BudgetDto updateBudget(UUID budgetId, UpdateBudgetRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Budget budget = budgetRepository.findByCompanyIdAndId(companyId, budgetId)
                .orElseThrow(() -> new EntityNotFoundException("Budget not found: " + budgetId));

        if (request.notes() != null) budget.setNotes(request.notes());

        // Replace all lines
        budget.getLines().clear();
        for (UpdateBudgetRequest.LineRequest lr : request.lines()) {
            BudgetLine line = new BudgetLine();
            line.setMonth(lr.month());
            line.setAmount(lr.amount());
            budget.getLines().add(line);
        }

        return toDto(budgetRepository.save(budget));
    }

    // ── Overspend check ──────────────────────────────────────────────────────

    @HasPermission("finance:manage_budgets")
    @Transactional(readOnly = true)
    public OverspendResult checkOverspend(UUID categoryId, int year, int month, BigDecimal additionalAmount) {
        UUID companyId = platformApi.getCurrentCompanyId();

        // Find the budget for this category/year
        BigDecimal budgeted = budgetRepository
                .findByCompanyIdAndYearAndCategoryIdAndProjectSiteId(companyId, year, categoryId, null)
                .flatMap(b -> b.getLines().stream()
                        .filter(l -> l.getMonth() == month).findFirst())
                .map(BudgetLine::getAmount)
                .orElse(BigDecimal.ZERO);

        // Compute actual spend from journal_line for the category's default account in period
        BigDecimal actual = queryActualSpend(companyId, categoryId, year, month);

        BigDecimal totalWithNew = actual.add(additionalAmount != null ? additionalAmount : BigDecimal.ZERO);
        BigDecimal variance = budgeted.subtract(totalWithNew);
        boolean overspent = variance.compareTo(BigDecimal.ZERO) < 0;

        return new OverspendResult(categoryId, year, month, budgeted, actual, variance, overspent);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private BigDecimal queryActualSpend(UUID companyId, UUID categoryId, int year, int month) {
        // Join journal_line → journal_entry → period → expense_category via account
        String sql = """
                SELECT COALESCE(SUM(jl.debit), 0)
                FROM finance.journal_line jl
                JOIN finance.journal_entry je ON je.id = jl.entry_id
                JOIN finance.financial_period fp ON fp.id = je.period_id
                JOIN finance.expense_category ec ON ec.default_account_id = jl.account_id
                WHERE je.company_id = :companyId
                  AND ec.id = :categoryId
                  AND fp.year = :year
                  AND fp.month = :month
                """;

        Object result = entityManager.createNativeQuery(sql)
                .setParameter("companyId", companyId)
                .setParameter("categoryId", categoryId)
                .setParameter("year", year)
                .setParameter("month", month)
                .getSingleResult();

        return result instanceof BigDecimal bd ? bd : new BigDecimal(result.toString());
    }

    private BudgetDto toDto(Budget b) {
        List<BudgetLineDto> lineDtos = b.getLines().stream()
                .map(l -> new BudgetLineDto(l.getId(), l.getMonth(), l.getAmount()))
                .toList();
        BigDecimal annualTotal = b.getLines().stream()
                .map(BudgetLine::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new BudgetDto(b.getId(), b.getCompanyId(), b.getYear(),
                b.getCategoryId(), b.getProjectSiteId(), b.getNotes(), annualTotal, lineDtos);
    }
}
