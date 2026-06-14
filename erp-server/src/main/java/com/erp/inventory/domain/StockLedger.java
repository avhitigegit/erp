package com.erp.inventory.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Immutable
@Entity
@Table(name = "stock_ledger", schema = "inventory")
@Getter
@Setter
public class StockLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false, updatable = false)
    private UUID companyId;

    @Column(name = "item_id", nullable = false, updatable = false)
    private UUID itemId;

    @Column(name = "store_id", nullable = false, updatable = false)
    private UUID storeId;

    @Column(name = "transaction_date", nullable = false, updatable = false)
    private Instant transactionDate;

    @Column(name = "doc_type", nullable = false, updatable = false, length = 20)
    private String docType;

    @Column(name = "doc_id", nullable = false, updatable = false)
    private UUID docId;

    @Column(name = "doc_line_id", updatable = false)
    private UUID docLineId;

    @Column(name = "qty_in", nullable = false, updatable = false, precision = 15, scale = 3)
    private BigDecimal qtyIn = BigDecimal.ZERO;

    @Column(name = "qty_out", nullable = false, updatable = false, precision = 15, scale = 3)
    private BigDecimal qtyOut = BigDecimal.ZERO;

    @Column(name = "unit_cost", nullable = false, updatable = false, precision = 15, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "running_balance", nullable = false, updatable = false, precision = 15, scale = 3)
    private BigDecimal runningBalance;

    @Column(name = "running_avg_cost", nullable = false, updatable = false, precision = 15, scale = 2)
    private BigDecimal runningAvgCost;

    @Column(updatable = false, length = 500)
    private String notes;

    @Column(name = "created_by", nullable = false, updatable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
