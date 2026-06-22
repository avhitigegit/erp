package com.erp.inventory.web;

import com.erp.inventory.application.InventoryDashboardService;
import com.erp.inventory.application.IssueNoteService;
import com.erp.inventory.web.dto.*;
import com.erp.platform.api.ExcelExportService;
import com.erp.platform.api.PlatformApi;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/inventory/issue-notes")
@RequiredArgsConstructor
public class IssueNoteController {

    private final IssueNoteService          service;
    private final InventoryDashboardService dashboardService;
    private final ExcelExportService        excelExportService;
    private final PlatformApi              platformApi;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssueNoteDetailDto create(@RequestBody @Valid CreateIssueNoteRequest request) {
        return service.createIssueNote(request);
    }

    @GetMapping
    public Page<IssueNoteSummaryDto> list(
            @RequestParam(required = false) UUID storeId,
            Pageable pageable) {
        return service.listIssueNotes(storeId, pageable);
    }

    @GetMapping("/{id}")
    public IssueNoteDetailDto getById(@PathVariable UUID id) {
        return service.getIssueNote(id);
    }

    @PostMapping("/{id}/confirm")
    public IssueNoteDetailDto confirm(@PathVariable UUID id) {
        return service.confirmIssue(id);
    }

    @PostMapping("/{id}/void")
    public IssueNoteDetailDto voidNote(
            @PathVariable UUID id,
            @RequestBody @Valid VoidIssueNoteRequest request) {
        return service.voidIssueNote(id, request.reason());
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export() {
        UUID companyId = platformApi.getCurrentCompanyId();
        List<String> headers = List.of("Issue Number", "Store", "Issued To Type", "Issued To", "Date", "Status");
        List<List<Object>> rows = dashboardService.getIssueNotesForExport(companyId);
        byte[] data = excelExportService.export("Issue Notes", headers, rows);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"issue-notes.xlsx\"")
                .body(data);
    }
}
