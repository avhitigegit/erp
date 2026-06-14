package com.erp.platform.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record WorkflowStepResponse(
        UUID       id,
        UUID       workflowId,
        int        stepOrder,
        String     label,
        UUID       approverRoleId,
        UUID       approverUserId,
        BigDecimal minAmount,
        BigDecimal maxAmount
) {}
