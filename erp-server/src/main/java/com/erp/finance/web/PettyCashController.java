package com.erp.finance.web;

import com.erp.finance.application.PettyCashService;
import com.erp.finance.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class PettyCashController {

    private final PettyCashService service;

    // ── Floats ─────────────────────────────────────────────────────────────────

    @GetMapping("/finance/petty-cash/floats")
    public List<FloatDto> listFloats() {
        return service.listFloats();
    }

    @PostMapping("/finance/petty-cash/floats")
    @ResponseStatus(HttpStatus.CREATED)
    public FloatDto createFloat(@Valid @RequestBody CreateFloatRequest request) {
        return service.createFloat(request);
    }

    @GetMapping("/finance/petty-cash/floats/{id}")
    public FloatDto getFloat(@PathVariable UUID id) {
        return service.getFloat(id);
    }

    // ── Vouchers ───────────────────────────────────────────────────────────────

    @PostMapping("/finance/petty-cash/floats/{floatId}/vouchers")
    @ResponseStatus(HttpStatus.CREATED)
    public VoucherDetailDto createVoucher(@PathVariable UUID floatId,
                                          @Valid @RequestBody CreateVoucherRequest request) {
        return service.createVoucher(floatId, request);
    }

    @GetMapping("/finance/petty-cash/floats/{floatId}/vouchers")
    public List<VoucherSummaryDto> listVouchers(@PathVariable UUID floatId) {
        return service.listVouchers(floatId);
    }

    @PostMapping("/finance/petty-cash/vouchers/{id}/void")
    public VoucherDetailDto voidVoucher(@PathVariable UUID id,
                                        @RequestBody String reason) {
        return service.voidVoucher(id, reason);
    }

    // ── Replenishment ──────────────────────────────────────────────────────────

    @PostMapping("/finance/petty-cash/floats/{floatId}/replenishment-request")
    @ResponseStatus(HttpStatus.CREATED)
    public ReplenishmentDto requestReplenishment(@PathVariable UUID floatId) {
        return service.requestReplenishment(floatId);
    }

    @PostMapping("/finance/petty-cash/replenishments/{id}/complete")
    public ReplenishmentDto completeReplenishment(@PathVariable UUID id,
                                                   @Valid @RequestBody CompleteReplenishmentRequest request) {
        return service.completeReplenishment(id, request);
    }
}
