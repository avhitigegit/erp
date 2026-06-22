package com.erp.platform.web;

import com.erp.platform.application.ManagementDashboardService;
import com.erp.platform.web.dto.ManagementDashboardDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard/management")
@RequiredArgsConstructor
public class ManagementDashboardController {

    private final ManagementDashboardService dashboardService;

    @GetMapping
    public ManagementDashboardDto get() {
        return dashboardService.getDashboard();
    }
}
