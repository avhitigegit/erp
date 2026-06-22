package com.erp.platform.application;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardRefreshServiceTest {

    @Mock  JdbcTemplate jdbcTemplate;
    @InjectMocks DashboardRefreshService service;

    @Test
    void refreshAll_callsRefreshForAllViews() {
        service.refreshAll();

        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate, times(5)).execute(sqlCaptor.capture());

        List<String> sqls = sqlCaptor.getAllValues();
        assertThat(sqls).anyMatch(s -> s.contains("mv_monthly_spend_by_category"));
        assertThat(sqls).anyMatch(s -> s.contains("mv_spend_by_project_site"));
        assertThat(sqls).anyMatch(s -> s.contains("mv_supplier_ageing_snapshot"));
        assertThat(sqls).anyMatch(s -> s.contains("mv_stock_valuation"));
        assertThat(sqls).anyMatch(s -> s.contains("mv_payroll_cost_by_site"));
        assertThat(sqls).allMatch(s -> s.startsWith("REFRESH MATERIALIZED VIEW CONCURRENTLY"));
    }

    @Test
    void refreshView_executesCorrectSql() {
        service.refreshView("mv_stock_valuation");

        verify(jdbcTemplate).execute("REFRESH MATERIALIZED VIEW CONCURRENTLY mv_stock_valuation");
    }

    @Test
    void refreshView_propagatesExceptionAsIllegalState() {
        doThrow(new RuntimeException("DB error"))
                .when(jdbcTemplate).execute(anyString());

        assertThatThrownBy(() -> service.refreshView("mv_stock_valuation"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("mv_stock_valuation")
                .hasCauseInstanceOf(RuntimeException.class);
    }

    @Test
    void getViewNames_returnsAllFiveViews() {
        List<String> views = service.getViewNames();

        assertThat(views).hasSize(5);
        assertThat(views).containsExactly(
                "mv_monthly_spend_by_category",
                "mv_spend_by_project_site",
                "mv_supplier_ageing_snapshot",
                "mv_stock_valuation",
                "mv_payroll_cost_by_site"
        );
    }
}
