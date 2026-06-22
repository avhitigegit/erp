package com.erp.hr.web;

import com.erp.hr.application.SalaryAdvanceService;
import com.erp.hr.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/hr/salary-advances")
@RequiredArgsConstructor
public class SalaryAdvanceController {

    private final SalaryAdvanceService service;

    @PostMapping
    public ResponseEntity<SalaryAdvanceDto> submit(@Valid @RequestBody SubmitAdvanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.submitAdvance(request));
    }

    @GetMapping
    public Page<SalaryAdvanceDto> list(Pageable pageable) {
        return service.listAdvances(pageable);
    }

    @GetMapping("/{id}")
    public SalaryAdvanceDto get(@PathVariable UUID id) {
        return service.getAdvance(id);
    }

    @PostMapping("/{id}/cancel")
    public SalaryAdvanceDto cancel(@PathVariable UUID id) {
        return service.cancelAdvance(id);
    }
}
