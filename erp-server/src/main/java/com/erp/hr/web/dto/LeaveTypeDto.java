package com.erp.hr.web.dto;

import java.util.UUID;

public record LeaveTypeDto(
        UUID id,
        String code,
        String name,
        int daysPerYear,
        boolean paid,
        boolean carryForward
) {}
