package com.erp.platform.application;

import com.erp.platform.api.ApprovalCompletedEvent;
import com.erp.platform.api.ApprovalRejectedEvent;
import com.erp.platform.domain.*;
import com.erp.platform.infrastructure.*;
import com.erp.platform.web.dto.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ApprovalService {

    private final ApprovalWorkflowRepository workflowRepository;
    private final ApprovalStepRepository     stepRepository;
    private final ApprovalInstanceRepository instanceRepository;
    private final ApprovalActionRepository   actionRepository;
    private final UserRoleRepository         userRoleRepository;
    private final AppUserRepository          userRepository;
    private final NotificationRepository     notificationRepository;
    private final ApplicationEventPublisher  eventPublisher;
    private final CurrentUser                currentUser;

    @Transactional
    public ApprovalInstanceDto initiateApproval(InitiateApprovalRequest request) {
        UUID companyId = currentUser.getCompanyId();

        ApprovalWorkflow workflow = workflowRepository
                .findByCompanyIdAndDocumentTypeAndIsActive(companyId, request.documentType(), true)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No active approval workflow for: " + request.documentType()));

        List<ApprovalStep> steps = stepRepository
                .findByWorkflowIdOrderByStepOrderAsc(workflow.getId());

        ApprovalStep firstStep = steps.stream()
                .filter(s -> isEligible(s, request.amount()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No eligible approval step found for the given amount"));

        var instance = new ApprovalInstance();
        instance.setCompanyId(companyId);
        instance.setDocumentType(request.documentType());
        instance.setDocumentId(request.documentId());
        instance.setDocumentNumber(request.documentNumber());
        instance.setAmount(request.amount());
        instance.setCurrentStep(firstStep.getStepOrder());
        instance.setStatus("pending");
        instance.setCreatedBy(request.requestedByUserId());

        ApprovalInstance saved = instanceRepository.save(instance);
        notifyApprovers(firstStep, saved);
        return toDto(saved);
    }

    @Transactional
    public ApprovalInstanceDto approve(UUID instanceId, String comment) {
        UUID actorId = currentUser.getUserId();
        ApprovalInstance instance = loadPendingInstance(instanceId);
        ApprovalStep currentStep = resolveCurrentStep(instance);
        validateActor(currentStep, actorId);

        String actorName = userRepository.findById(actorId)
                .map(AppUser::getUsername).orElse("unknown");
        recordAction(instance, currentStep.getStepOrder(), actorId, actorName, "approved", comment);

        List<ApprovalStep> allSteps = stepRepository
                .findByWorkflowIdOrderByStepOrderAsc(currentStep.getWorkflowId());

        allSteps.stream()
                .filter(s -> s.getStepOrder() > instance.getCurrentStep())
                .filter(s -> isEligible(s, instance.getAmount()))
                .findFirst()
                .ifPresentOrElse(
                        next -> {
                            instance.setCurrentStep(next.getStepOrder());
                            notifyApprovers(next, instance);
                        },
                        () -> {
                            instance.setStatus("approved");
                            instance.setCompletedAt(Instant.now());
                            eventPublisher.publishEvent(new ApprovalCompletedEvent(
                                    instance.getDocumentType(), instance.getDocumentId(),
                                    instance.getId(), "approved", instance.getCompletedAt()));
                        });

        return toDto(instanceRepository.save(instance));
    }

    @Transactional
    public ApprovalInstanceDto reject(UUID instanceId, String comment) {
        UUID actorId = currentUser.getUserId();
        ApprovalInstance instance = loadPendingInstance(instanceId);
        ApprovalStep currentStep = resolveCurrentStep(instance);
        validateActor(currentStep, actorId);

        String actorName = userRepository.findById(actorId)
                .map(AppUser::getUsername).orElse("unknown");
        recordAction(instance, currentStep.getStepOrder(), actorId, actorName, "rejected", comment);

        instance.setStatus("rejected");
        instance.setCompletedAt(Instant.now());

        eventPublisher.publishEvent(new ApprovalRejectedEvent(
                instance.getDocumentType(), instance.getDocumentId(),
                instance.getId(), "rejected", instance.getCompletedAt()));

        return toDto(instanceRepository.save(instance));
    }

    @Transactional(readOnly = true)
    public ApprovalInstanceDto getInstanceStatus(UUID instanceId) {
        return toDto(instanceRepository.findById(instanceId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Approval instance not found: " + instanceId)));
    }

    @Transactional(readOnly = true)
    public List<ApprovalInstanceDto> getPendingForUser(UUID userId) {
        return instanceRepository.findPendingForUser(userId).stream()
                .map(this::toDto)
                .toList();
    }

    // ── helpers ────────────────────────────────────────────────────────────────

    private ApprovalInstance loadPendingInstance(UUID instanceId) {
        ApprovalInstance instance = instanceRepository.findById(instanceId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Approval instance not found: " + instanceId));
        if (!"pending".equals(instance.getStatus())) {
            throw new IllegalStateException(
                    "Instance is not pending — current status: " + instance.getStatus());
        }
        return instance;
    }

    private ApprovalStep resolveCurrentStep(ApprovalInstance instance) {
        ApprovalWorkflow workflow = workflowRepository
                .findByCompanyIdAndDocumentTypeAndIsActive(
                        instance.getCompanyId(), instance.getDocumentType(), true)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No active workflow for: " + instance.getDocumentType()));
        return stepRepository
                .findByWorkflowIdAndStepOrder(workflow.getId(), instance.getCurrentStep())
                .orElseThrow(() -> new IllegalStateException(
                        "Step " + instance.getCurrentStep() + " not found in workflow"));
    }

    private void validateActor(ApprovalStep step, UUID actorId) {
        if (step.getApproverUserId() != null) {
            if (!step.getApproverUserId().equals(actorId)) {
                throw new AccessDeniedException("You are not the assigned approver for this step");
            }
        } else if (step.getApproverRoleId() != null) {
            boolean hasRole = userRoleRepository.findByIdUserId(actorId).stream()
                    .anyMatch(ur -> ur.getId().getRoleId().equals(step.getApproverRoleId()));
            if (!hasRole) {
                throw new AccessDeniedException(
                        "You do not have the required role to approve this step");
            }
        } else {
            throw new IllegalStateException("Step has no configured approver");
        }
    }

    private void recordAction(ApprovalInstance instance, int stepOrder,
                              UUID actorId, String actorName,
                              String decision, String comment) {
        var action = new ApprovalAction();
        action.setInstanceId(instance.getId());
        action.setStepOrder(stepOrder);
        action.setActorId(actorId);
        action.setActorName(actorName);
        action.setDecision(decision);
        action.setComment(comment);
        actionRepository.save(action);
    }

    private void notifyApprovers(ApprovalStep step, ApprovalInstance instance) {
        List<UUID> recipients = new ArrayList<>();
        if (step.getApproverUserId() != null) {
            recipients.add(step.getApproverUserId());
        } else if (step.getApproverRoleId() != null) {
            userRoleRepository.findByIdRoleId(step.getApproverRoleId())
                    .forEach(ur -> recipients.add(ur.getId().getUserId()));
        }

        String payload = String.format(
                "{\"documentType\":\"%s\",\"documentNumber\":\"%s\",\"instanceId\":\"%s\"}",
                instance.getDocumentType(),
                instance.getDocumentNumber() != null ? instance.getDocumentNumber() : "",
                instance.getId());

        for (UUID recipientId : recipients) {
            var n = new Notification();
            n.setCompanyId(instance.getCompanyId());
            n.setRecipientUserId(recipientId);
            n.setChannel("email");
            n.setTemplateKey("approval.pending");
            n.setPayload(payload);
            n.setStatus("pending");
            notificationRepository.save(n);
        }
    }

    private boolean isEligible(ApprovalStep step, BigDecimal amount) {
        if (amount == null) return true;
        if (step.getMinAmount() != null && amount.compareTo(step.getMinAmount()) < 0) return false;
        if (step.getMaxAmount() != null && amount.compareTo(step.getMaxAmount()) > 0) return false;
        return true;
    }

    private ApprovalInstanceDto toDto(ApprovalInstance i) {
        List<ApprovalActionDto> actions = actionRepository
                .findByInstanceIdOrderByStepOrderAsc(i.getId()).stream()
                .map(a -> new ApprovalActionDto(
                        a.getId(), a.getInstanceId(), a.getStepOrder(),
                        a.getActorId(), a.getActorName(), a.getDecision(),
                        a.getComment(), a.getDecidedAt()))
                .toList();
        return new ApprovalInstanceDto(
                i.getId(), i.getCompanyId(), i.getDocumentType(),
                i.getDocumentId(), i.getDocumentNumber(), i.getStatus(),
                i.getCurrentStep(), i.getAmount(),
                i.getCreatedAt(), i.getCompletedAt(), actions);
    }
}
