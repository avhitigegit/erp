package com.erp.finance.web;

import com.erp.finance.api.FinancialPeriodDto;
import com.erp.finance.application.FinancialPeriodService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/finance/periods")
@RequiredArgsConstructor
public class FinancialPeriodController {

    private final FinancialPeriodService service;

    @GetMapping
    public List<FinancialPeriodDto> list() {
        return service.listPeriods();
    }

    @PostMapping("/{id}/lock")
    public FinancialPeriodDto lock(@PathVariable UUID id) {
        return service.lockPeriod(id);
    }
}
