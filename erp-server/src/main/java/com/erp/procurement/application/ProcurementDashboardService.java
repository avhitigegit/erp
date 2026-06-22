package com.erp.procurement.application;

import com.erp.platform.api.PlatformApi;
import com.erp.procurement.web.dto.ProcurementDashboardDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProcurementDashboardService {

    private final JdbcTemplate jdbc;
    private final PlatformApi platformApi;

    public ProcurementDashboardDto getDashboard() {
        UUID companyId = platformApi.getCurrentCompanyId();
        int year = LocalDate.now().getYear();

        long openPRs = count("""
                SELECT COUNT(*) FROM procurement.purchase_requisition
                WHERE company_id = ? AND status NOT IN ('cancelled','rejected','po_raised')
                """, companyId);

        long activePOs = count("""
                SELECT COUNT(*) FROM procurement.purchase_order
                WHERE company_id = ? AND status NOT IN ('cancelled','voided')
                """, companyId);

        BigDecimal committedValue = scalar("""
                SELECT COALESCE(SUM(total_amount), 0) FROM procurement.purchase_order
                WHERE company_id = ? AND status IN ('approved','in_progress','partially_received','fully_received')
                """, companyId);

        long pendingGrns = count("""
                SELECT COUNT(*) FROM inventory.grn WHERE company_id = ? AND status = 'draft'
                """, companyId);

        List<ProcurementDashboardDto.StatusCount> prByStatus = jdbc.query("""
                SELECT status, COUNT(*) AS cnt
                FROM procurement.purchase_requisition
                WHERE company_id = ?
                GROUP BY status
                ORDER BY cnt DESC
                """,
                (rs, i) -> new ProcurementDashboardDto.StatusCount(rs.getString("status"), rs.getLong("cnt")),
                companyId);

        List<ProcurementDashboardDto.SpendRow> topSpend = jdbc.query("""
                SELECT category_name, SUM(total_debit) AS total_spend
                FROM mv_monthly_spend_by_category
                WHERE company_id = ? AND year = ?
                GROUP BY category_name
                ORDER BY total_spend DESC
                LIMIT 10
                """,
                (rs, i) -> new ProcurementDashboardDto.SpendRow(
                        rs.getString("category_name"),
                        rs.getBigDecimal("total_spend")),
                companyId, year);

        return new ProcurementDashboardDto(openPRs, activePOs, committedValue, pendingGrns, prByStatus, topSpend);
    }

    public List<List<Object>> getPRsForExport(UUID companyId) {
        return jdbc.query("""
                SELECT pr.pr_number, pr.status, pr.purpose, pr.needed_by, pr.created_at
                FROM procurement.purchase_requisition pr
                WHERE pr.company_id = ?
                ORDER BY pr.created_at DESC
                """,
                (rs, i) -> List.<Object>of(
                        rs.getString("pr_number"),
                        rs.getString("status"),
                        rs.getString("purpose"),
                        safeStr(rs.getObject("needed_by")),
                        safeStr(rs.getObject("created_at"))),
                companyId);
    }

    public List<List<Object>> getPOsForExport(UUID companyId) {
        return jdbc.query("""
                SELECT po.po_number, s.name AS supplier_name, po.total_amount,
                       po.status, po.order_date, po.payment_type
                FROM procurement.purchase_order po
                LEFT JOIN procurement.supplier s ON s.id = po.supplier_id
                WHERE po.company_id = ?
                ORDER BY po.order_date DESC
                """,
                (rs, i) -> List.<Object>of(
                        rs.getString("po_number"),
                        rs.getString("supplier_name"),
                        rs.getBigDecimal("total_amount"),
                        rs.getString("status"),
                        safeStr(rs.getObject("order_date")),
                        rs.getString("payment_type")),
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
