package com.erp.platform.web;

import com.erp.platform.application.ApprovalService;
import com.erp.platform.application.CurrentUser;
import com.erp.platform.web.dto.ApprovalDecisionRequest;
import com.erp.platform.web.dto.ApprovalInstanceDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/approvals")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;
    private final CurrentUser     currentUser;

    @GetMapping("/pending")
    public List<ApprovalInstanceDto> getPending() {
        return approvalService.getPendingForUser(currentUser.getUserId());
    }

    @GetMapping("/{id}")
    public ApprovalInstanceDto getStatus(@PathVariable UUID id) {
        return approvalService.getInstanceStatus(id);
    }

    @PostMapping("/{id}/approve")
    public ApprovalInstanceDto approve(
            @PathVariable UUID id,
            @RequestBody ApprovalDecisionRequest request) {
        return approvalService.approve(id, request.comment());
    }

    @PostMapping("/{id}/reject")
    public ApprovalInstanceDto reject(
            @PathVariable UUID id,
            @RequestBody ApprovalDecisionRequest request) {
        return approvalService.reject(id, request.comment());
    }
}
