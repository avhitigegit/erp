package com.erp.inventory.application;

import com.erp.inventory.web.dto.InventoryDashboardDto;
import com.erp.platform.api.PlatformApi;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InventoryDashboardService {

    private final JdbcTemplate jdbc;
    private final PlatformApi platformApi;

    public InventoryDashboardDto getDashboard() {
        UUID companyId = platformApi.getCurrentCompanyId();

        BigDecimal totalValue = scalar("""
                SELECT COALESCE(SUM(total_value), 0) FROM mv_stock_valuation WHERE company_id = ?
                """, companyId);

        long totalItems = count("""
                SELECT COUNT(*) FROM mv_stock_valuation WHERE company_id = ?
                """, companyId);

        long zeroItems = count("""
                SELECT COUNT(*) FROM mv_stock_valuation WHERE company_id = ? AND qty_on_hand = 0
                """, companyId);

        List<InventoryDashboardDto.StoreStockRow> byStore = jdbc.query("""
                SELECT store_name,
                       COUNT(*)         AS item_count,
                       COALESCE(SUM(total_value), 0) AS total_value
                FROM mv_stock_valuation
                WHERE company_id = ?
                GROUP BY store_name
                ORDER BY total_value DESC
                """,
                (rs, i) -> new InventoryDashboardDto.StoreStockRow(
                        rs.getString("store_name"),
                        rs.getLong("item_count"),
                        rs.getBigDecimal("total_value")),
                companyId);

        return new InventoryDashboardDto(totalValue, totalItems, zeroItems, byStore);
    }

    public List<List<Object>> getStockForExport(UUID companyId) {
        return jdbc.query("""
                SELECT store_name, item_code, item_name, category_name,
                       qty_on_hand, avg_cost, total_value
                FROM mv_stock_valuation
                WHERE company_id = ?
                ORDER BY store_name, item_name
                """,
                (rs, i) -> List.<Object>of(
                        rs.getString("store_name"),
                        rs.getString("item_code"),
                        rs.getString("item_name"),
                        rs.getString("category_name"),
                        rs.getBigDecimal("qty_on_hand"),
                        rs.getBigDecimal("avg_cost"),
                        rs.getBigDecimal("total_value")),
                companyId);
    }

    public List<List<Object>> getIssueNotesForExport(UUID companyId) {
        return jdbc.query("""
                SELECT i.issue_number, s.name AS store_name,
                       i.issued_to_type, i.issued_to_label, i.issued_date, i.status
                FROM inventory.issue_note i
                JOIN inventory.store s ON s.id = i.store_id
                WHERE i.company_id = ?
                ORDER BY i.issued_date DESC
                """,
                (rs, i) -> List.<Object>of(
                        rs.getString("issue_number"),
                        rs.getString("store_name"),
                        rs.getString("issued_to_type"),
                        rs.getString("issued_to_label"),
                        safeStr(rs.getObject("issued_date")),
                        rs.getString("status")),
                companyId);
    }

    private long count(String sql, UUID companyId) {
        Long r = jdbc.queryForObject(sql, Long.class, companyId);
        return r != null ? r : 0L;
    }

    private BigDecimal scalar(String sql, UUID companyId) {
        BigDecimal r = jdbc.queryForObject(sql, BigDecimal.class, companyId);
        return r != null ? r : BigDecimal.ZERO;
    }

    private String safeStr(Object val) {
        return val != null ? val.toString() : "";
    }
}
