package com.erp.finance.application.listener;

import com.erp.procurement.PurchaseOrderIssuedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Records PO commitments for informational tracking.
 * Formal commitment accounting (encumbrance) is deferred to Phase 2.
 */
@Slf4j
@Component
public class PurchaseOrderIssuedListener {

    @ApplicationModuleListener
    public void on(PurchaseOrderIssuedEvent event) {
        log.info("Finance commitment note: PO {} issued to supplier {}, amount={}, payment={}",
                event.poNumber(), event.supplierId(), event.totalAmount(), event.paymentType());
        // Phase 2: create encumbrance journal entry here
    }
}
