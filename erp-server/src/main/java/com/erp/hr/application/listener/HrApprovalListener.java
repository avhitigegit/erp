package com.erp.hr.application.listener;

import com.erp.hr.application.LeaveService;
import com.erp.hr.application.SalaryAdvanceService;
import com.erp.platform.api.ApprovalCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class HrApprovalListener {

    private final LeaveService         leaveService;
    private final SalaryAdvanceService salaryAdvanceService;

    @ApplicationModuleListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onApprovalCompleted(ApprovalCompletedEvent event) {
        switch (event.documentType()) {
            case "LEAVE_REQUEST" -> {
                log.info("Leave request {} approved/rejected: {}", event.documentId(), event.finalDecision());
                leaveService.handleApprovalResult(event.instanceId(), event.finalDecision());
            }
            case "SALARY_ADVANCE" -> {
                log.info("Salary advance {} approved/rejected: {}", event.documentId(), event.finalDecision());
                salaryAdvanceService.handleApprovalResult(event.instanceId(), event.finalDecision());
            }
            default -> { /* other modules handle their own approvals */ }
        }
    }
}
