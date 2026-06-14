package com.erp.inventory.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "grn_line", schema = "inventory",
        indexes = @Index(name = "idx_grn_line_grn", columnList = "grn_id"))
@Getter
@Setter
public class GrnLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grn_id", nullable = false)
    private Grn grn;

    @Column(name = "po_line_id")
    private UUID poLineId;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "qty_received", nullable = false, precision = 15, scale = 3)
    private BigDecimal qtyReceived;

    @Column(name = "unit_cost", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "line_total", nullable = false, precision = 15, scale = 2)
    private BigDecimal lineTotal;

    @Column(name = "discrepancy_note", length = 500)
    private String discrepancyNote;

    @Column(name = "line_number", nullable = false)
    private Integer lineNumber;
}
