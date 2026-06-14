package com.erp.platform.web.dto;

import java.util.List;
import java.util.UUID;

public record WorkflowResponse(
        UUID   id,
        UUID   companyId,
        String documentType,
        String name,
        boolean isActive,
        List<WorkflowStepResponse> steps
) {}
