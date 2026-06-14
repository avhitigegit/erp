package com.erp.procurement.web;

import com.erp.procurement.application.PurchaseRequisitionService;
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
@RequestMapping("/procurement/requisitions")
@RequiredArgsConstructor
public class PurchaseRequisitionController {

    private final PurchaseRequisitionService prService;

    @PostMapping
    public ResponseEntity<PRDetailDto> create(@Valid @RequestBody CreatePRRequest request) {
        PRDetailDto dto = prService.createPR(request);
        return ResponseEntity.created(URI.create("/procurement/requisitions/" + dto.id())).body(dto);
    }

    @GetMapping
    public Page<PRSummaryDto> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID projectSiteId,
            @RequestParam(required = false) UUID requesterId,
            Pageable pageable) {
        return prService.listPRs(status, projectSiteId, requesterId, pageable);
    }

    @GetMapping("/{id}")
    public PRDetailDto get(@PathVariable UUID id) {
        return prService.getPR(id);
    }

    @PostMapping("/{id}/submit")
    public PRDetailDto submit(@PathVariable UUID id) {
        return prService.submitForApproval(id);
    }

    @PostMapping("/{id}/cancel")
    public PRDetailDto cancel(@PathVariable UUID id,
                               @Valid @RequestBody CancelPRRequest request) {
        return prService.cancelPR(id, request.reason());
    }

    @PutMapping("/{id}/lines")
    public PRDetailDto updateLines(@PathVariable UUID id,
                                    @Valid @RequestBody UpdatePRLinesRequest request) {
        return prService.updatePRLines(id, request.lines());
    }
}
