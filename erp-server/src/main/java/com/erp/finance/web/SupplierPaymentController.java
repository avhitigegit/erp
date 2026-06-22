package com.erp.finance.web;

import com.erp.finance.application.SupplierPayableService;
import com.erp.finance.web.dto.RecordPaymentRequest;
import com.erp.finance.web.dto.SupplierPaymentDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SupplierPaymentController {

    private final SupplierPayableService service;

    @PostMapping("/finance/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public SupplierPaymentDto recordPayment(@Valid @RequestBody RecordPaymentRequest request) {
        return service.recordPayment(request);
    }

    @GetMapping("/finance/payments")
    public Page<SupplierPaymentDto> listPayments(
            @RequestParam(required = false) UUID supplierId,
            @PageableDefault(size = 20, sort = "paymentDate") Pageable pageable) {
        return service.listPayments(supplierId, pageable);
    }

    @GetMapping("/finance/payments/{id}")
    public SupplierPaymentDto getPayment(@PathVariable UUID id) {
        return service.getPayment(id);
    }
}
