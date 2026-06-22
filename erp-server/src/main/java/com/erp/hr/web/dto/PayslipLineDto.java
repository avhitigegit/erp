package com.erp.hr.web.dto;

import java.math.BigDecimal;

public record PayslipLineDto(
        String componentCode,
        String componentName,
        String componentType,
        BigDecimal amount,
        int lineNumber
) {}
