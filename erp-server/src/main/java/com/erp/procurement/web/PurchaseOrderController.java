package com.erp.procurement.web;

import com.erp.procurement.application.PurchaseOrderService;
import com.erp.procurement.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/procurement/purchase-orders")
@RequiredArgsConstructor
public class PurchaseOrderController {

    private final PurchaseOrderService poService;

    @PostMapping("/from-quotation")
    public ResponseEntity<PODetailDto> createFromQuotation(
            @Valid @RequestBody FromQuotationPORequest request) {
        PODetailDto dto = poService.createPOFromQuotation(request);
        return ResponseEntity.created(URI.create("/procurement/purchase-orders/" + dto.id())).body(dto);
    }

    @PostMapping("/direct")
    public ResponseEntity<PODetailDto> createDirect(
            @Valid @RequestBody CreateDirectPORequest request) {
        PODetailDto dto = poService.createDirectPO(request);
        return ResponseEntity.created(URI.create("/procurement/purchase-orders/" + dto.id())).body(dto);
    }

    @GetMapping
    public Page<POSummaryDto> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID supplierId,
            Pageable pageable) {
        return poService.listPOs(status, supplierId, pageable);
    }

    @GetMapping("/{id}")
    public PODetailDto get(@PathVariable UUID id) {
        return poService.getPO(id);
    }

    @PostMapping("/{id}/issue")
    public PODetailDto issue(@PathVariable UUID id) {
        return poService.issuePO(id);
    }

    @PostMapping("/{id}/cancel")
    public PODetailDto cancel(@PathVariable UUID id,
                               @Valid @RequestBody CancelPORequest request) {
        return poService.cancelPO(id, request.reason());
    }
}
