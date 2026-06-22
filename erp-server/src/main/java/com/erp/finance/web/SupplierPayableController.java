package com.erp.finance.web;

import com.erp.finance.application.FinanceDashboardService;
import com.erp.finance.application.SupplierPayableService;
import com.erp.finance.web.dto.AgeingReportDto;
import com.erp.finance.web.dto.SupplierPayableDto;
import com.erp.platform.api.ExcelExportService;
import com.erp.platform.api.PlatformApi;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SupplierPayableController {

    private final SupplierPayableService service;
    private final FinanceDashboardService dashboardService;
    private final ExcelExportService     excelExportService;
    private final PlatformApi           platformApi;

    @GetMapping("/finance/payables")
    public List<SupplierPayableDto> listPayables(@RequestParam(required = false) UUID supplierId) {
        return service.listPayables(supplierId);
    }

    @GetMapping("/finance/payables/ageing")
    public AgeingReportDto getAgeingReport() {
        return service.getAgeingReport();
    }

    @GetMapping("/finance/payables/export")
    public ResponseEntity<byte[]> export() {
        UUID companyId = platformApi.getCurrentCompanyId();
        List<String> headers = List.of("Reference", "Type", "Original Amount", "Outstanding", "Due Date", "Status");
        List<List<Object>> rows = dashboardService.getPayablesForExport(companyId);
        byte[] data = excelExportService.export("Supplier Payables", headers, rows);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"supplier-payables.xlsx\"")
                .body(data);
    }
}
