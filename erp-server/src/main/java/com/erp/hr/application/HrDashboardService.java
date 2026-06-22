package com.erp.hr.application;

import com.erp.hr.web.dto.HrDashboardDto;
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
public class HrDashboardService {

    private final JdbcTemplate jdbc;
    private final PlatformApi platformApi;

    public HrDashboardDto getDashboard() {
        UUID companyId = platformApi.getCurrentCompanyId();
        int year  = LocalDate.now().getYear();
        int month = LocalDate.now().getMonthValue();

        long activeEmployees = count("""
                SELECT COUNT(*) FROM hr.employee
                WHERE company_id = ? AND employment_status = 'active' AND deleted = false
                """, companyId);

        long onLeave = count("""
                SELECT COUNT(DISTINCT employee_id) FROM hr.leave_request
                WHERE company_id = ? AND status = 'approved'
                  AND start_date <= CURRENT_DATE AND end_date >= CURRENT_DATE
                """, companyId);

        long pendingLeaves = count("""
                SELECT COUNT(*) FROM hr.leave_request
                WHERE company_id = ? AND status = 'pending_approval'
                """, companyId);

        BigDecimal payrollCost = scalar("""
                SELECT COALESCE(SUM(total_gross), 0) FROM hr.payroll_run
                WHERE company_id = ? AND period_year = ? AND period_month = ? AND status = 'posted'
                """, companyId, year, month);

        List<HrDashboardDto.SiteCostRow> bySite = jdbc.query("""
                SELECT project_site_id, headcount, total_gross, total_net_pay
                FROM mv_payroll_cost_by_site
                WHERE company_id = ? AND year = ? AND month = ?
                ORDER BY total_gross DESC
                """,
                (rs, i) -> new HrDashboardDto.SiteCostRow(
                        rs.getObject("project_site_id", UUID.class),
                        rs.getInt("headcount"),
                        rs.getBigDecimal("total_gross"),
                        rs.getBigDecimal("total_net_pay")),
                companyId, year, month);

        return new HrDashboardDto(activeEmployees, onLeave, pendingLeaves, payrollCost, bySite);
    }

    public List<List<Object>> getAttendanceForExport(UUID companyId, int year, int month) {
        return jdbc.query("""
                SELECT e.emp_number,
                       e.first_name || ' ' || e.last_name AS emp_name,
                       a.attendance_date, a.status, a.in_time, a.out_time, a.overtime_hours
                FROM hr.attendance a
                JOIN hr.employee e ON e.id = a.employee_id
                WHERE a.company_id = ?
                  AND EXTRACT(YEAR  FROM a.attendance_date) = ?
                  AND EXTRACT(MONTH FROM a.attendance_date) = ?
                ORDER BY e.emp_number, a.attendance_date
                """,
                (rs, i) -> List.<Object>of(
                        rs.getString("emp_number"),
                        rs.getString("emp_name"),
                        safeStr(rs.getObject("attendance_date")),
                        rs.getString("status"),
                        safeStr(rs.getObject("in_time")),
                        safeStr(rs.getObject("out_time")),
                        rs.getBigDecimal("overtime_hours")),
                companyId, year, month);
    }

    public List<List<Object>> getPayslipsForExport(UUID companyId, UUID runId) {
        return jdbc.query("""
                SELECT p.emp_number, p.emp_name, p.gross_salary,
                       p.epf_employee, p.epf_employer, p.etf,
                       p.advance_deduction, p.net_salary,
                       p.bank_name, p.branch, p.account_number
                FROM hr.payslip p
                JOIN hr.payroll_run r ON r.id = p.payroll_run_id
                WHERE r.company_id = ? AND p.payroll_run_id = ?
                ORDER BY p.emp_number
                """,
                (rs, i) -> List.<Object>of(
                        rs.getString("emp_number"),
                        rs.getString("emp_name"),
                        rs.getBigDecimal("gross_salary"),
                        rs.getBigDecimal("epf_employee"),
                        rs.getBigDecimal("epf_employer"),
                        rs.getBigDecimal("etf"),
                        rs.getBigDecimal("advance_deduction"),
                        rs.getBigDecimal("net_salary"),
                        rs.getString("bank_name"),
                        rs.getString("branch"),
                        rs.getString("account_number")),
                companyId, runId);
    }

    private long count(String sql, Object... params) {
        Long r = jdbc.queryForObject(sql, Long.class, params);
        return r != null ? r : 0L;
    }

    private BigDecimal scalar(String sql, Object... params) {
        BigDecimal r = jdbc.queryForObject(sql, BigDecimal.class, params);
        return r != null ? r : BigDecimal.ZERO;
    }

    private String safeStr(Object val) {
        return val != null ? val.toString() : "";
    }
}
