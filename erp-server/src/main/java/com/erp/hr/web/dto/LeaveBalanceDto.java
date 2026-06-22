package com.erp.hr.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record LeaveBalanceDto(
        UUID leaveTypeId,
        String leaveTypeCode,
        String leaveTypeName,
        int year,
        BigDecimal entitled,
        BigDecimal used,
        BigDecimal remaining
) {}
