package com.erp.inventory.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "stock_adjustment_line", schema = "inventory",
        indexes = @Index(name = "idx_stock_adj_line_adj", columnList = "adjustment_id"))
@Getter
@Setter
public class StockAdjustmentLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "adjustment_id", nullable = false)
    private StockAdjustment adjustment;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "qty_change", nullable = false, precision = 15, scale = 3)
    private BigDecimal qtyChange;

    @Column(name = "unit_cost", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "current_balance", nullable = false, precision = 15, scale = 3)
    private BigDecimal currentBalance;

    @Column(name = "line_number", nullable = false)
    private Integer lineNumber;
}
