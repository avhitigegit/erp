package com.erp.finance.web;

import com.erp.finance.web.dto.FinanceDashboardDto;
import com.erp.finance.application.FinanceDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard/finance")
@RequiredArgsConstructor
public class FinanceDashboardController {

    private final FinanceDashboardService dashboardService;

    @GetMapping
    public FinanceDashboardDto get() {
        return dashboardService.getDashboard();
    }
}
