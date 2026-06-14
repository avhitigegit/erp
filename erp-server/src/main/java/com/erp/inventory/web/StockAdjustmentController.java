package com.erp.inventory.web;

import com.erp.inventory.application.StockAdjustmentService;
import com.erp.inventory.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/inventory/stock-adjustments")
@RequiredArgsConstructor
public class StockAdjustmentController {

    private final StockAdjustmentService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdjustmentDetailDto create(@RequestBody @Valid CreateAdjustmentRequest request) {
        return service.createAdjustment(request);
    }

    @GetMapping
    public Page<AdjustmentSummaryDto> list(
            @RequestParam(required = false) UUID storeId,
            Pageable pageable) {
        return service.listAdjustments(storeId, pageable);
    }

    @GetMapping("/{id}")
    public AdjustmentDetailDto getById(@PathVariable UUID id) {
        return service.getAdjustment(id);
    }

    @PostMapping("/{id}/void")
    public AdjustmentDetailDto voidAdj(
            @PathVariable UUID id,
            @RequestBody @Valid VoidAdjustmentRequest request) {
        return service.voidAdjustment(id, request.reason());
    }
}
