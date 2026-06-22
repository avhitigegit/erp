package com.erp.finance.application;

import com.erp.finance.domain.Budget;
import com.erp.finance.domain.BudgetLine;
import com.erp.finance.infrastructure.BudgetLineRepository;
import com.erp.finance.infrastructure.BudgetRepository;
import com.erp.finance.web.dto.*;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    @Mock BudgetRepository     budgetRepository;
    @Mock BudgetLineRepository budgetLineRepository;
    @Mock EntityManager        entityManager;
    @Mock PlatformApi         platformApi;

    @InjectMocks BudgetService service;

    private final UUID companyId  = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(platformApi.getCurrentCompanyId()).thenReturn(companyId);
    }

    // ── createBudget ─────────────────────────────────────────────────────────────

    @Test
    void createBudget_persistsWithLines() {
        when(budgetRepository.findByCompanyIdAndYearAndCategoryIdAndProjectSiteId(
                companyId, 2026, categoryId, null)).thenReturn(Optional.empty());

        Budget saved = budget(categoryId, 2026, List.of(
                line(1, "10000.00"), line(2, "10000.00"), line(3, "10000.00")));
        when(budgetRepository.save(any(Budget.class))).thenReturn(saved);

        var req = new CreateBudgetRequest(2026, categoryId, null, "Test",
                List.of(
                        new CreateBudgetRequest.LineRequest(1, new BigDecimal("10000")),
                        new CreateBudgetRequest.LineRequest(2, new BigDecimal("10000")),
                        new CreateBudgetRequest.LineRequest(3, new BigDecimal("10000"))
                ));

        BudgetDto result = service.createBudget(req);

        assertThat(result.year()).isEqualTo(2026);
        assertThat(result.categoryId()).isEqualTo(categoryId);
        assertThat(result.lines()).hasSize(3);
        assertThat(result.annualTotal()).isEqualByComparingTo("30000.00");
    }

    @Test
    void createBudget_duplicate_throwsIllegalArgument() {
        when(budgetRepository.findByCompanyIdAndYearAndCategoryIdAndProjectSiteId(
                companyId, 2026, categoryId, null))
                .thenReturn(Optional.of(budget(categoryId, 2026, List.of())));

        var req = new CreateBudgetRequest(2026, categoryId, null, null,
                List.of(new CreateBudgetRequest.LineRequest(1, BigDecimal.TEN)));

        assertThatThrownBy(() -> service.createBudget(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }

    // ── checkOverspend ───────────────────────────────────────────────────────────

    @Test
    void checkOverspend_belowBudget_returnsNotOverspent() {
        BudgetLine feb = line(2, "50000.00");
        Budget b = budget(categoryId, 2026, List.of(feb));
        when(budgetRepository.findByCompanyIdAndYearAndCategoryIdAndProjectSiteId(
                companyId, 2026, categoryId, null)).thenReturn(Optional.of(b));

        Query q = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(q);
        when(q.setParameter(anyString(), any())).thenReturn(q);
        when(q.getSingleResult()).thenReturn(new BigDecimal("30000.00")); // actual spend so far

        OverspendResult result = service.checkOverspend(categoryId, 2026, 2, new BigDecimal("10000.00"));

        assertThat(result.budgeted()).isEqualByComparingTo("50000.00");
        assertThat(result.actual()).isEqualByComparingTo("30000.00");
        // variance = 50000 - (30000 + 10000) = 10000
        assertThat(result.variance()).isEqualByComparingTo("10000.00");
        assertThat(result.overspent()).isFalse();
    }

    @Test
    void checkOverspend_exceedsBudget_returnsOverspent() {
        BudgetLine march = line(3, "20000.00");
        Budget b = budget(categoryId, 2026, List.of(march));
        when(budgetRepository.findByCompanyIdAndYearAndCategoryIdAndProjectSiteId(
                companyId, 2026, categoryId, null)).thenReturn(Optional.of(b));

        Query q = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(q);
        when(q.setParameter(anyString(), any())).thenReturn(q);
        when(q.getSingleResult()).thenReturn(new BigDecimal("18000.00"));

        // Adding 5000 → total 23000 > budget 20000
        OverspendResult result = service.checkOverspend(categoryId, 2026, 3, new BigDecimal("5000.00"));

        assertThat(result.overspent()).isTrue();
        assertThat(result.variance()).isEqualByComparingTo("-3000.00");
    }

    @Test
    void checkOverspend_noBudgetDefined_treatsBudgetAsZero() {
        when(budgetRepository.findByCompanyIdAndYearAndCategoryIdAndProjectSiteId(
                companyId, 2026, categoryId, null)).thenReturn(Optional.empty());

        Query q = mock(Query.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(q);
        when(q.setParameter(anyString(), any())).thenReturn(q);
        when(q.getSingleResult()).thenReturn(BigDecimal.ZERO);

        OverspendResult result = service.checkOverspend(categoryId, 2026, 1, new BigDecimal("100.00"));

        assertThat(result.budgeted()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.overspent()).isTrue();
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private Budget budget(UUID catId, int year, List<BudgetLine> lines) {
        Budget b = new Budget();
        b.setId(UUID.randomUUID());
        b.setCompanyId(companyId);
        b.setYear(year);
        b.setCategoryId(catId);
        b.setLines(new ArrayList<>(lines));
        return b;
    }

    private BudgetLine line(int month, String amount) {
        BudgetLine l = new BudgetLine();
        l.setId(UUID.randomUUID());
        l.setMonth(month);
        l.setAmount(new BigDecimal(amount));
        return l;
    }
}
