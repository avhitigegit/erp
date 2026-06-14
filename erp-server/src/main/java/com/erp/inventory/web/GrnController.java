package com.erp.inventory.web;

import com.erp.inventory.application.GrnService;
import com.erp.inventory.web.dto.CreateGrnRequest;
import com.erp.inventory.web.dto.GrnDetailDto;
import com.erp.inventory.web.dto.GrnSummaryDto;
import com.erp.inventory.web.dto.VoidGrnRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/inventory/grns")
@RequiredArgsConstructor
public class GrnController {

    private final GrnService grnService;

    @PostMapping
    public ResponseEntity<GrnDetailDto> create(@Valid @RequestBody CreateGrnRequest request) {
        GrnDetailDto dto = grnService.createGRN(request);
        return ResponseEntity.created(URI.create("/inventory/grns/" + dto.id())).body(dto);
    }

    @GetMapping
    public Page<GrnSummaryDto> list(
            @RequestParam(required = false) UUID poId,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) UUID storeId,
            Pageable pageable) {
        return grnService.listGRNs(poId, supplierId, storeId, pageable);
    }

    @GetMapping("/{id}")
    public GrnDetailDto get(@PathVariable UUID id) {
        return grnService.getGRN(id);
    }

    @PostMapping("/{id}/confirm")
    public GrnDetailDto confirm(@PathVariable UUID id) {
        return grnService.confirmGRN(id);
    }

    @PostMapping("/{id}/void")
    public GrnDetailDto voidGrn(@PathVariable UUID id,
                                 @Valid @RequestBody VoidGrnRequest request) {
        return grnService.voidGRN(id, request.reason());
    }
}
