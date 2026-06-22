package com.erp.hr.web;

import com.erp.hr.application.HrDashboardService;
import com.erp.hr.application.PayrollService;
import com.erp.hr.application.PayslipReportService;
import com.erp.hr.web.dto.*;
import com.erp.platform.api.ExcelExportService;
import com.erp.platform.api.PlatformApi;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/hr/payroll-runs")
@RequiredArgsConstructor
public class PayrollController {

    private final PayrollService       payrollService;
    private final PayslipReportService reportService;
    private final HrDashboardService   dashboardService;
    private final ExcelExportService   excelExportService;
    private final PlatformApi         platformApi;

    @PostMapping
    public ResponseEntity<PayrollRunDto> createRun(@Valid @RequestBody CreatePayrollRunRequest req) {
        return ResponseEntity.status(201).body(payrollService.createRun(req));
    }

    @GetMapping
    public List<PayrollRunDto> listRuns() {
        return payrollService.listPayrollRuns();
    }

    @GetMapping("/{id}")
    public PayrollRunDto getRun(@PathVariable UUID id) {
        return payrollService.getPayrollRun(id);
    }

    @PostMapping("/{id}/calculate")
    public PayrollRunDto calculate(@PathVariable UUID id) {
        return payrollService.calculateRun(id);
    }

    @PostMapping("/{id}/approve")
    public PayrollRunDto approve(@PathVariable UUID id) {
        return payrollService.approveRun(id);
    }

    @PostMapping("/{id}/post")
    public PayrollRunDto post(@PathVariable UUID id) {
        return payrollService.postRun(id);
    }

    @PostMapping("/{id}/mark-paid")
    public PayrollRunDto markPaid(@PathVariable UUID id) {
        return payrollService.markPaid(id);
    }

    @GetMapping("/{id}/payslips")
    public List<PayslipDto> getPayslips(@PathVariable UUID id) {
        return payrollService.getPayslips(id);
    }

    @GetMapping("/{id}/bank-transfer-lines")
    public List<BankTransferLineDto> getBankTransferLines(@PathVariable UUID id) {
        return payrollService.getBankTransferLines(id);
    }

    @GetMapping("/{id}/bank-file")
    public ResponseEntity<byte[]> getBankFile(@PathVariable UUID id) {
        byte[] csv = payrollService.generateBankFile(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bank-transfer-" + id + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/{runId}/payslips/{employeeId}/pdf")
    public ResponseEntity<byte[]> getPayslipPdf(@PathVariable String runId,
                                                 @PathVariable String employeeId) {
        byte[] html = reportService.generatePayslipHtml(runId, employeeId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"payslip-" + employeeId + ".html\"")
                .contentType(MediaType.TEXT_HTML)
                .body(html);
    }

    @GetMapping("/{id}/payslips/export")
    public ResponseEntity<byte[]> exportPayslips(@PathVariable UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        List<String> headers = List.of(
                "Emp No", "Employee Name", "Gross Salary", "EPF (Emp)", "EPF (Employer)",
                "ETF", "Advance Ded.", "Net Salary", "Bank", "Branch", "Account No");
        List<List<Object>> rows = dashboardService.getPayslipsForExport(companyId, id);
        byte[] data = excelExportService.export("Payslips", headers, rows);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"payslips-" + id + ".xlsx\"")
                .body(data);
    }
}
