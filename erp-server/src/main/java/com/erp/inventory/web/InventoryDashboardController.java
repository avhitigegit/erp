package com.erp.inventory.web;

import com.erp.inventory.application.InventoryDashboardService;
import com.erp.inventory.web.dto.InventoryDashboardDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard/inventory")
@RequiredArgsConstructor
public class InventoryDashboardController {

    private final InventoryDashboardService dashboardService;

    @GetMapping
    public InventoryDashboardDto get() {
        return dashboardService.getDashboard();
    }
}
