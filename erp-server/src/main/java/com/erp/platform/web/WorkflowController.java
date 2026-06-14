package com.erp.platform.web;

import com.erp.platform.application.WorkflowConfigService;
import com.erp.platform.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/platform/approval-workflows")
@RequiredArgsConstructor
public class WorkflowController {

    private final WorkflowConfigService workflowConfigService;

    @GetMapping
    public List<WorkflowResponse> list() {
        return workflowConfigService.listWorkflows();
    }

    @PostMapping
    public ResponseEntity<WorkflowResponse> create(
            @Valid @RequestBody CreateWorkflowRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workflowConfigService.createWorkflow(request));
    }

    @GetMapping("/{id}")
    public WorkflowResponse get(@PathVariable UUID id) {
        return workflowConfigService.getWorkflow(id);
    }

    @PutMapping("/{id}")
    public WorkflowResponse update(
            @PathVariable UUID id,
            @RequestBody UpdateWorkflowRequest request) {
        return workflowConfigService.updateWorkflow(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        workflowConfigService.deleteWorkflow(id);
    }

    @PostMapping("/{id}/steps")
    public WorkflowResponse replaceSteps(
            @PathVariable UUID id,
            @Valid @RequestBody List<WorkflowStepRequest> steps) {
        return workflowConfigService.replaceSteps(id, steps);
    }
}
