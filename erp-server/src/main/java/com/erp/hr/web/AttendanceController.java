package com.erp.hr.web;

import com.erp.hr.application.AttendanceService;
import com.erp.hr.application.HrDashboardService;
import com.erp.hr.web.dto.*;
import com.erp.platform.api.ExcelExportService;
import com.erp.platform.api.PlatformApi;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/hr/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService  service;
    private final HrDashboardService dashboardService;
    private final ExcelExportService excelExportService;
    private final PlatformApi       platformApi;

    @PostMapping
    public ResponseEntity<AttendanceDto> record(@Valid @RequestBody RecordAttendanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.recordAttendance(request));
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<AttendanceDto>> bulkRecord(@RequestBody List<RecordAttendanceRequest> requests) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.bulkRecord(requests));
    }

    @GetMapping
    public List<AttendanceDto> getAttendance(
            @RequestParam UUID employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.getAttendance(employeeId, from, to);
    }

    @GetMapping("/summary")
    public AttendanceSummaryDto getSummary(@RequestParam UUID employeeId,
                                           @RequestParam int year,
                                           @RequestParam int month) {
        return service.getSummary(employeeId, year, month);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam int year, @RequestParam int month) {
        UUID companyId = platformApi.getCurrentCompanyId();
        List<String> headers = List.of("Emp No", "Employee Name", "Date", "Status", "In Time", "Out Time", "OT Hours");
        List<List<Object>> rows = dashboardService.getAttendanceForExport(companyId, year, month);
        byte[] data = excelExportService.export("Attendance " + year + "-" + month, headers, rows);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"attendance-" + year + "-" + month + ".xlsx\"")
                .body(data);
    }
}
