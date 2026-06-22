package com.erp.procurement.web;

import com.erp.procurement.application.ProcurementDashboardService;
import com.erp.procurement.web.dto.ProcurementDashboardDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard/procurement")
@RequiredArgsConstructor
public class ProcurementDashboardController {

    private final ProcurementDashboardService dashboardService;

    @GetMapping
    public ProcurementDashboardDto get() {
        return dashboardService.getDashboard();
    }
}
