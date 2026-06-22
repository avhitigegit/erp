package com.erp.finance.application;

import com.erp.finance.web.dto.FinanceDashboardDto;
import com.erp.platform.api.PlatformApi;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FinanceDashboardService {

    private final JdbcTemplate jdbc;
    private final PlatformApi platformApi;

    public FinanceDashboardDto getDashboard() {
        UUID companyId = platformApi.getCurrentCompanyId();
        int year  = LocalDate.now().getYear();
        int month = LocalDate.now().getMonthValue();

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

        BigDecimal pettyCashBalance = scalar("""
                SELECT COALESCE(SUM(current_balance), 0) FROM finance.petty_cash_float
                WHERE company_id = ? AND status = 'active'
                """, companyId);

        BigDecimal pettyCashSpend = jdbc.queryForObject("""
                SELECT COALESCE(SUM(amount), 0) FROM finance.petty_cash_voucher
                WHERE company_id = ? AND status = 'approved'
                  AND EXTRACT(YEAR FROM voucher_date) = ?
                  AND EXTRACT(MONTH FROM voucher_date) = ?
                """, BigDecimal.class, companyId, year, month);

        FinanceDashboardDto.AgeingSummary ageing = jdbc.query("""
                SELECT COALESCE(SUM(current_balance), 0)  AS cur,
                       COALESCE(SUM(overdue_30),       0) AS o30,
                       COALESCE(SUM(overdue_60),       0) AS o60,
                       COALESCE(SUM(overdue_90_plus),  0) AS o90,
                       COALESCE(SUM(total_outstanding),0) AS tot
                FROM mv_supplier_ageing_snapshot
                WHERE company_id = ?
                """,
                rs -> {
                    if (rs.next()) {
                        return new FinanceDashboardDto.AgeingSummary(
                                rs.getBigDecimal("cur"),
                                rs.getBigDecimal("o30"),
                                rs.getBigDecimal("o60"),
                                rs.getBigDecimal("o90"),
                                rs.getBigDecimal("tot"));
                    }
                    return new FinanceDashboardDto.AgeingSummary(
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                            BigDecimal.ZERO, BigDecimal.ZERO);
                },
                companyId);

        return new FinanceDashboardDto(totalPayables, overduePayables, bankBalance, unreconciledTxns,
                pettyCashBalance, pettyCashSpend != null ? pettyCashSpend : BigDecimal.ZERO, ageing);
    }

    public List<List<Object>> getPayablesForExport(UUID companyId) {
        return jdbc.query("""
                SELECT sp.source_number, sp.source_type, sp.original_amount,
                       sp.outstanding_balance, sp.due_date, sp.status
                FROM finance.supplier_payable sp
                WHERE sp.company_id = ? AND sp.status != 'voided'
                ORDER BY sp.due_date ASC
                """,
                (rs, i) -> List.<Object>of(
                        rs.getString("source_number"),
                        rs.getString("source_type"),
                        rs.getBigDecimal("original_amount"),
                        rs.getBigDecimal("outstanding_balance"),
                        safeStr(rs.getObject("due_date")),
                        rs.getString("status")),
                companyId);
    }

    public List<List<Object>> getVouchersForExport(UUID companyId) {
        return jdbc.query("""
                SELECT v.voucher_number, v.voucher_date, v.payee, v.amount, v.status
                FROM finance.petty_cash_voucher v
                WHERE v.company_id = ?
                ORDER BY v.voucher_date DESC
                """,
                (rs, i) -> List.<Object>of(
                        rs.getString("voucher_number"),
                        safeStr(rs.getObject("voucher_date")),
                        rs.getString("payee"),
                        rs.getBigDecimal("amount"),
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
