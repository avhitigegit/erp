package com.erp.platform.web;

import com.erp.platform.api.HasPermission;
import com.erp.platform.application.DashboardRefreshService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/platform/admin")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final DashboardRefreshService refreshService;

    @HasPermission("platform:admin")
    @PostMapping("/refresh-dashboards")
    public ResponseEntity<Map<String, Object>> refreshAll() {
        refreshService.refreshAll();
        return ResponseEntity.ok(Map.of(
                "status", "refreshed",
                "views", refreshService.getViewNames(),
                "refreshedAt", Instant.now().toString()
        ));
    }

    @HasPermission("platform:admin")
    @PostMapping("/refresh-dashboards/{viewName}")
    public ResponseEntity<Map<String, Object>> refreshSingle(@PathVariable String viewName) {
        if (!refreshService.getViewNames().contains(viewName)) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Unknown view: " + viewName,
                           "available", refreshService.getViewNames()));
        }
        refreshService.refreshView(viewName);
        return ResponseEntity.ok(Map.of(
                "status", "refreshed",
                "view", viewName,
                "refreshedAt", Instant.now().toString()
        ));
    }

    @HasPermission("platform:admin")
    @GetMapping("/dashboard-views")
    public List<String> listViews() {
        return refreshService.getViewNames();
    }
}
