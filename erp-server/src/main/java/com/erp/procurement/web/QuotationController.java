package com.erp.procurement.web;

import com.erp.procurement.application.QuotationService;
import com.erp.procurement.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class QuotationController {

    private final QuotationService quotationService;

    @PostMapping("/procurement/requisitions/{requisitionId}/quotations")
    public ResponseEntity<QuotationDto> addQuotation(
            @PathVariable UUID requisitionId,
            @Valid @RequestBody CreateQuotationRequest request) {
        QuotationDto dto = quotationService.addQuotation(requisitionId, request);
        return ResponseEntity
                .created(URI.create("/procurement/quotations/" + dto.id()))
                .body(dto);
    }

    @PutMapping("/procurement/quotations/{id}")
    public QuotationDto updateQuotation(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateQuotationRequest request) {
        return quotationService.updateQuotation(id, request);
    }

    @DeleteMapping("/procurement/quotations/{id}")
    public ResponseEntity<Void> deleteQuotation(@PathVariable UUID id) {
        quotationService.deleteQuotation(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/procurement/requisitions/{requisitionId}/quotation-comparison")
    public QuotationComparisonDto getComparison(@PathVariable UUID requisitionId) {
        return quotationService.getQuotationComparison(requisitionId);
    }

    @PostMapping("/procurement/requisitions/{requisitionId}/select-quotation")
    public ResponseEntity<Void> selectQuotation(
            @PathVariable UUID requisitionId,
            @Valid @RequestBody SelectQuotationRequest request) {
        quotationService.selectQuotation(requisitionId, request);
        return ResponseEntity.ok().build();
    }
}
