package com.erp.platform.application;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Refreshes PostgreSQL materialized views used by dashboard APIs.
 * Runs nightly at 1:00am and can be triggered on-demand via admin endpoint.
 *
 * REFRESH CONCURRENTLY requires a unique index on each view (created in V37).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardRefreshService {

    private final JdbcTemplate jdbcTemplate;

    private static final List<String> VIEWS = List.of(
            "mv_monthly_spend_by_category",
            "mv_spend_by_project_site",
            "mv_supplier_ageing_snapshot",
            "mv_stock_valuation",
            "mv_payroll_cost_by_site"
    );

    @Scheduled(cron = "0 0 1 * * *")
    public void refreshAll() {
        log.info("Dashboard view refresh started (nightly)");
        long t0 = System.currentTimeMillis();
        VIEWS.forEach(this::refreshView);
        log.info("Dashboard view refresh completed in {} ms", System.currentTimeMillis() - t0);
    }

    public void refreshView(String viewName) {
        try {
            jdbcTemplate.execute("REFRESH MATERIALIZED VIEW CONCURRENTLY " + viewName);
            log.info("Refreshed: {}", viewName);
        } catch (Exception ex) {
            log.error("Failed to refresh {}: {}", viewName, ex.getMessage());
            throw new IllegalStateException("View refresh failed: " + viewName, ex);
        }
    }

    public List<String> getViewNames() {
        return VIEWS;
    }
}
