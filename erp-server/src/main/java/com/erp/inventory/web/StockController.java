package com.erp.inventory.web;

import com.erp.inventory.application.InventoryDashboardService;
import com.erp.inventory.application.StockLedgerService;
import com.erp.inventory.web.dto.StockBalanceDto;
import com.erp.inventory.web.dto.StockLedgerDto;
import com.erp.platform.api.ExcelExportService;
import com.erp.platform.api.PlatformApi;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/inventory/stock")
@RequiredArgsConstructor
public class StockController {

    private final StockLedgerService        stockLedgerService;
    private final InventoryDashboardService dashboardService;
    private final ExcelExportService        excelExportService;
    private final PlatformApi              platformApi;

    @GetMapping("/balance")
    public List<StockBalanceDto> getBalance(
            @RequestParam UUID storeId,
            @RequestParam(required = false) UUID itemId) {
        if (itemId != null) {
            return List.of(stockLedgerService.getCurrentBalance(itemId, storeId));
        }
        return stockLedgerService.getBalancesByStore(storeId);
    }

    @GetMapping("/ledger")
    public List<StockLedgerDto> getLedger(
            @RequestParam UUID itemId,
            @RequestParam UUID storeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return stockLedgerService.getLedger(itemId, storeId, from, to);
    }

    @GetMapping("/balance/export")
    public ResponseEntity<byte[]> exportBalance() {
        UUID companyId = platformApi.getCurrentCompanyId();
        List<String> headers = List.of("Store", "Item Code", "Item Name", "Category", "Qty On Hand", "Avg Cost", "Total Value");
        List<List<Object>> rows = dashboardService.getStockForExport(companyId);
        byte[] data = excelExportService.export("Stock Balance", headers, rows);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"stock-balance.xlsx\"")
                .body(data);
    }
}
