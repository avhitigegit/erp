package com.erp.hr.web;

import com.erp.hr.application.LeaveService;
import com.erp.hr.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/hr")
@RequiredArgsConstructor
public class LeaveController {

    private final LeaveService service;

    @GetMapping("/leave-types")
    public List<LeaveTypeDto> listLeaveTypes() {
        return service.listLeaveTypes();
    }

    @PostMapping("/employees/{employeeId}/leave-entitlements")
    @ResponseStatus(HttpStatus.CREATED)
    public void grantEntitlements(@PathVariable UUID employeeId,
                                  @RequestParam int year) {
        service.grantYearlyEntitlements(employeeId, year);
    }

    @GetMapping("/employees/{employeeId}/leave-balance")
    public List<LeaveBalanceDto> getLeaveBalance(@PathVariable UUID employeeId,
                                                 @RequestParam int year) {
        return service.getLeaveBalance(employeeId, year);
    }

    @PostMapping("/leave-requests")
    public ResponseEntity<LeaveRequestDto> submitLeaveRequest(@Valid @RequestBody SubmitLeaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.submitLeaveRequest(request));
    }

    @GetMapping("/leave-requests")
    public Page<LeaveRequestDto> listLeaveRequests(
            @RequestParam(required = false) String status,
            Pageable pageable) {
        return service.listLeaveRequests(status, pageable);
    }

    @PostMapping("/leave-requests/{id}/cancel")
    public LeaveRequestDto cancelLeaveRequest(@PathVariable UUID id) {
        return service.cancelLeaveRequest(id);
    }
}
