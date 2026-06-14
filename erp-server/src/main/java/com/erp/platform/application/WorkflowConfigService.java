package com.erp.platform.application;

import com.erp.platform.domain.ApprovalStep;
import com.erp.platform.domain.ApprovalWorkflow;
import com.erp.platform.infrastructure.ApprovalStepRepository;
import com.erp.platform.infrastructure.ApprovalWorkflowRepository;
import com.erp.platform.api.HasPermission;
import com.erp.platform.web.dto.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class WorkflowConfigService {

    private final ApprovalWorkflowRepository workflowRepository;
    private final ApprovalStepRepository     stepRepository;
    private final CurrentUser                currentUser;

    @HasPermission("platform:manage_settings")
    @Transactional(readOnly = true)
    public List<WorkflowResponse> listWorkflows() {
        return workflowRepository.findByCompanyId(currentUser.getCompanyId())
                .stream().map(this::toResponse).toList();
    }

    @HasPermission("platform:manage_settings")
    @Transactional(readOnly = true)
    public WorkflowResponse getWorkflow(UUID id) {
        return toResponse(load(id));
    }

    @HasPermission("platform:manage_settings")
    @Transactional
    public WorkflowResponse createWorkflow(CreateWorkflowRequest request) {
        UUID companyId = currentUser.getCompanyId();

        workflowRepository.findByCompanyIdAndDocumentTypeAndIsActive(
                        companyId, request.documentType(), true)
                .ifPresent(w -> { throw new IllegalArgumentException(
                        "Active workflow already exists for: " + request.documentType()); });

        validateSteps(request.steps());

        var workflow = new ApprovalWorkflow();
        workflow.setCompanyId(companyId);
        workflow.setDocumentType(request.documentType());
        workflow.setName(request.name());
        workflow.setActive(true);

        ApprovalWorkflow saved = workflowRepository.save(workflow);
        saveSteps(saved.getId(), request.steps());
        return toResponse(saved);
    }

    @HasPermission("platform:manage_settings")
    @Transactional
    public WorkflowResponse updateWorkflow(UUID id, UpdateWorkflowRequest request) {
        ApprovalWorkflow workflow = load(id);
        if (request.name()     != null) workflow.setName(request.name());
        if (request.isActive() != null) workflow.setActive(request.isActive());
        return toResponse(workflowRepository.save(workflow));
    }

    @HasPermission("platform:manage_settings")
    @Transactional
    public void deleteWorkflow(UUID id) {
        ApprovalWorkflow workflow = load(id);
        workflow.setActive(false);
        workflowRepository.save(workflow);
    }

    @HasPermission("platform:manage_settings")
    @Transactional
    public WorkflowResponse replaceSteps(UUID workflowId, List<WorkflowStepRequest> steps) {
        ApprovalWorkflow workflow = load(workflowId);
        validateSteps(steps);
        stepRepository.deleteByWorkflowId(workflowId);
        saveSteps(workflowId, steps);
        return toResponse(workflow);
    }

    // â”€â”€ helpers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    private ApprovalWorkflow load(UUID id) {
        return workflowRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Workflow not found: " + id));
    }

    private void validateSteps(List<WorkflowStepRequest> steps) {
        if (steps == null || steps.isEmpty()) {
            throw new IllegalArgumentException("Workflow must have at least one step");
        }
        List<Integer> orders = steps.stream()
                .map(WorkflowStepRequest::stepOrder)
                .sorted().toList();
        boolean contiguous = IntStream.range(0, orders.size())
                .allMatch(i -> orders.get(i) == i + 1);
        if (!contiguous) {
            throw new IllegalArgumentException(
                    "Step orders must be contiguous starting from 1 (e.g. 1, 2, 3)");
        }
        for (WorkflowStepRequest s : steps) {
            if (s.approverRoleId() == null && s.approverUserId() == null) {
                throw new IllegalArgumentException(
                        "Step " + s.stepOrder() + " must have an approverRoleId or approverUserId");
            }
        }
    }

    private void saveSteps(UUID workflowId, List<WorkflowStepRequest> steps) {
        List<ApprovalStep> entities = steps.stream().map(req -> {
            var s = new ApprovalStep();
            s.setWorkflowId(workflowId);
            s.setStepOrder(req.stepOrder());
            s.setLabel(req.label());
            s.setApproverRoleId(req.approverRoleId());
            s.setApproverUserId(req.approverUserId());
            s.setMinAmount(req.minAmount());
            s.setMaxAmount(req.maxAmount());
            return s;
        }).toList();
        stepRepository.saveAll(entities);
    }

    private WorkflowResponse toResponse(ApprovalWorkflow w) {
        List<WorkflowStepResponse> steps = stepRepository
                .findByWorkflowIdOrderByStepOrderAsc(w.getId()).stream()
                .map(s -> new WorkflowStepResponse(
                        s.getId(), s.getWorkflowId(), s.getStepOrder(), s.getLabel(),
                        s.getApproverRoleId(), s.getApproverUserId(),
                        s.getMinAmount(), s.getMaxAmount()))
                .toList();
        return new WorkflowResponse(w.getId(), w.getCompanyId(), w.getDocumentType(),
                w.getName(), w.isActive(), steps);
    }
}
