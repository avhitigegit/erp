package com.erp.platform.application;

import com.erp.platform.api.PlatformApi;
import com.erp.platform.web.dto.ManagementDashboardDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ManagementDashboardService {

    private final JdbcTemplate jdbc;
    private final PlatformApi platformApi;

    public ManagementDashboardDto getDashboard() {
        UUID companyId = platformApi.getCurrentCompanyId();
        return new ManagementDashboardDto(
                getProcurementKpis(companyId),
                getInventoryKpis(companyId),
                getFinanceKpis(companyId),
                getHrKpis(companyId)
        );
    }

    private ManagementDashboardDto.ProcurementKpis getProcurementKpis(UUID companyId) {
        long openPRs = count("""
                SELECT COUNT(*) FROM procurement.purchase_requisition
                WHERE company_id = ? AND status NOT IN ('cancelled','rejected','po_raised')
                """, companyId);

        long pendingPOs = count("""
                SELECT COUNT(*) FROM platform.approval_instance
                WHERE company_id = ? AND document_type = 'PURCHASE_ORDER' AND status = 'pending'
                """, companyId);

        BigDecimal committed = scalar("""
                SELECT COALESCE(SUM(total_amount), 0) FROM procurement.purchase_order
                WHERE company_id = ? AND status IN ('approved','in_progress','partially_received','fully_received')
                """, companyId);

        return new ManagementDashboardDto.ProcurementKpis(openPRs, pendingPOs, committed);
    }

    private ManagementDashboardDto.InventoryKpis getInventoryKpis(UUID companyId) {
        BigDecimal stockValue = scalar("""
                SELECT COALESCE(SUM(total_value), 0) FROM mv_stock_valuation WHERE company_id = ?
                """, companyId);

        long zeroStock = count("""
                SELECT COUNT(*) FROM mv_stock_valuation WHERE company_id = ? AND qty_on_hand = 0
                """, companyId);

        long pendingGrns = count("""
                SELECT COUNT(*) FROM inventory.grn WHERE company_id = ? AND status = 'draft'
                """, companyId);

        return new ManagementDashboardDto.InventoryKpis(stockValue, zeroStock, pendingGrns);
    }

    private ManagementDashboardDto.FinanceKpis getFinanceKpis(UUID companyId) {
        BigDecimal totalPayables = scalar("""
                SELECT COALESCE(SUM(outstanding_balance), 0) FROM finance.supplier_payable
                WHERE company_id = ? AND status IN ('open','partial')
                """, companyId);

        BigDecimal overduePayables = scalar("""
                SELECT COALESCE(SUM(outstanding_balance), 0) FROM finance.supplier_payable
                WHERE company_id = ? AND status IN ('open','partial') AND due_date < CURRENT_DATE
                """, companyId);

        BigDecimal bankBalance = scalar("""
                SELECT COALESCE(SUM(current_balance), 0) FROM finance.bank_account
                WHERE company_id = ? AND is_active = true
                """, companyId);

        long unreconciledTxns = count("""
                SELECT COUNT(*) FROM finance.bank_transaction
                WHERE company_id = ? AND is_reconciled = false
                """, companyId);

        return new ManagementDashboardDto.FinanceKpis(totalPayables, overduePayables, bankBalance, unreconciledTxns);
    }

    private ManagementDashboardDto.HrKpis getHrKpis(UUID companyId) {
        long activeEmployees = count("""
                SELECT COUNT(*) FROM hr.employee
                WHERE company_id = ? AND employment_status = 'active' AND deleted = false
                """, companyId);

        long pendingLeaves = count("""
                SELECT COUNT(*) FROM hr.leave_request
                WHERE company_id = ? AND status = 'pending_approval'
                """, companyId);

        long pendingApprovals = count("""
                SELECT COUNT(*) FROM platform.approval_instance
                WHERE company_id = ? AND status = 'pending'
                """, companyId);

        return new ManagementDashboardDto.HrKpis(activeEmployees, pendingLeaves, pendingApprovals);
    }

    private long count(String sql, UUID companyId) {
        Long result = jdbc.queryForObject(sql, Long.class, companyId);
        return result != null ? result : 0L;
    }

    private BigDecimal scalar(String sql, UUID companyId) {
        BigDecimal result = jdbc.queryForObject(sql, BigDecimal.class, companyId);
        return result != null ? result : BigDecimal.ZERO;
    }
}
