package com.erp.hr.web;

import com.erp.hr.application.HrDashboardService;
import com.erp.hr.web.dto.HrDashboardDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard/hr")
@RequiredArgsConstructor
public class HrDashboardController {

    private final HrDashboardService dashboardService;

    @GetMapping
    public HrDashboardDto get() {
        return dashboardService.getDashboard();
    }
}
