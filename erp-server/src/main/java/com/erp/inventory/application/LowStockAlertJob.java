package com.erp.inventory.application;

import com.erp.inventory.StockBelowReorderLevelEvent;
import com.erp.inventory.infrastructure.StockBalanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class LowStockAlertJob {

    private final StockBalanceRepository balanceRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Scheduled(fixedDelay = 3_600_000)
    @Transactional(readOnly = true)
    public void checkLowStock() {
        var belowReorder = balanceRepository.findAllBelowReorderLevel();
        if (!belowReorder.isEmpty()) {
            log.info("Low stock: {} item(s) below reorder level", belowReorder.size());
            belowReorder.forEach(b -> eventPublisher.publishEvent(
                    new StockBelowReorderLevelEvent(
                            b.getItemId(), b.getStoreId(),
                            b.getCompanyId(), b.getQtyOnHand())));
        }
    }
}
