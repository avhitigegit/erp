package com.erp.hr.application;

import com.erp.hr.web.dto.PayslipDto;
import com.erp.hr.web.dto.PayslipLineDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Month;

/**
 * Generates a simple HTML payslip for download.
 * TODO: replace with JasperReports JRXML-based PDF when report templates are available.
 */
@Service
@RequiredArgsConstructor
public class PayslipReportService {

    private final PayrollService payrollService;

    public byte[] generatePayslipHtml(String runId, String employeeId) {
        var ps = payrollService.getPayslips(java.util.UUID.fromString(runId))
                .stream()
                .filter(p -> p.employeeId().toString().equals(employeeId))
                .findFirst()
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                        "Payslip not found for employee " + employeeId));
        return buildHtml(ps).getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private String buildHtml(PayslipDto ps) {
        String month = Month.of(ps.periodMonth()).name();
        StringBuilder sb = new StringBuilder("""
                <!DOCTYPE html><html><head><meta charset="UTF-8">
                <style>
                  body{font-family:Arial,sans-serif;font-size:13px;margin:30px}
                  h2{color:#2c3e50} table{border-collapse:collapse;width:100%}
                  th,td{border:1px solid #ccc;padding:6px 10px}
                  th{background:#f4f4f4} .right{text-align:right}
                </style></head><body>
                """);
        sb.append("<h2>PAYSLIP</h2>");
        sb.append("<p><b>Employee:</b> ").append(ps.empName())
          .append(" (").append(ps.empNumber()).append(")</p>");
        sb.append("<p><b>Period:</b> ").append(month).append(" ").append(ps.periodYear()).append("</p>");
        sb.append("<p><b>Days Worked:</b> ").append(ps.daysWorked())
          .append(" &nbsp; <b>OT Hours:</b> ").append(ps.otHours()).append("</p>");
        sb.append("<table><tr><th>Component</th><th>Type</th><th class='right'>Amount</th></tr>");
        for (PayslipLineDto line : ps.lines()) {
            sb.append("<tr><td>").append(line.componentName())
              .append("</td><td>").append(line.componentType())
              .append("</td><td class='right'>").append(line.amount())
              .append("</td></tr>");
        }
        sb.append("</table>");
        sb.append("<br><table>");
        sb.append("<tr><td><b>Gross Salary</b></td><td class='right'>").append(ps.grossSalary()).append("</td></tr>");
        sb.append("<tr><td><b>Total Deductions</b></td><td class='right'>").append(ps.totalDeductions()).append("</td></tr>");
        sb.append("<tr><td><b>Net Salary</b></td><td class='right'><b>").append(ps.netSalary()).append("</b></td></tr>");
        sb.append("</table>");
        sb.append("<br><p><b>EPF (Employee):</b> ").append(ps.epfEmployee())
          .append(" &nbsp; <b>EPF (Employer):</b> ").append(ps.epfEmployer())
          .append(" &nbsp; <b>ETF:</b> ").append(ps.etf()).append("</p>");
        if (ps.bankName() != null) {
            sb.append("<p><b>Bank:</b> ").append(ps.bankName())
              .append(" / ").append(ps.branch())
              .append(" &nbsp; <b>Account:</b> ").append(ps.accountNumber()).append("</p>");
        }
        sb.append("</body></html>");
        return sb.toString();
    }
}
