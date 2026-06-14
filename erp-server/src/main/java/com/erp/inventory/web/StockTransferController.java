package com.erp.inventory.web;

import com.erp.inventory.application.StockTransferService;
import com.erp.inventory.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/inventory/stock-transfers")
@RequiredArgsConstructor
public class StockTransferController {

    private final StockTransferService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransferDetailDto create(@RequestBody @Valid CreateTransferRequest request) {
        return service.createTransfer(request);
    }

    @GetMapping
    public Page<TransferSummaryDto> list(
            @RequestParam(required = false) UUID storeId,
            Pageable pageable) {
        return service.listTransfers(storeId, pageable);
    }

    @GetMapping("/{id}")
    public TransferDetailDto getById(@PathVariable UUID id) {
        return service.getTransfer(id);
    }

    @PostMapping("/{id}/complete")
    public TransferDetailDto complete(@PathVariable UUID id) {
        return service.completeTransfer(id);
    }
}
