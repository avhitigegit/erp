package com.erp.inventory.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_balance", schema = "inventory",
        uniqueConstraints = @UniqueConstraint(columnNames = {"item_id", "store_id"}))
@Getter
@Setter
public class StockBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "qty_on_hand", nullable = false, precision = 15, scale = 3)
    private BigDecimal qtyOnHand = BigDecimal.ZERO;

    @Column(name = "avg_cost", nullable = false, precision = 15, scale = 2)
    private BigDecimal avgCost = BigDecimal.ZERO;

    @Column(name = "last_updated", nullable = false)
    private Instant lastUpdated;
}
