package com.erp.platform.web;

import com.erp.platform.application.AppSettingService;
import com.erp.platform.web.dto.AppSettingResponse;
import com.erp.platform.web.dto.UpdateSettingRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/platform/settings")
@RequiredArgsConstructor
public class AppSettingController {

    private final AppSettingService appSettingService;

    @GetMapping
    public List<AppSettingResponse> list() {
        return appSettingService.listAll();
    }

    @PutMapping("/{key}")
    public AppSettingResponse update(
            @PathVariable String key,
            @Valid @RequestBody UpdateSettingRequest request) {
        return appSettingService.setValue(key, request);
    }
}
