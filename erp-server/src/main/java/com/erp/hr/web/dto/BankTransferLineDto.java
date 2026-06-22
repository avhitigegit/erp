package com.erp.hr.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record BankTransferLineDto(
        UUID employeeId,
        String empNumber,
        String empName,
        String bankName,
        String branch,
        String accountNumber,
        BigDecimal netAmount
) {}
