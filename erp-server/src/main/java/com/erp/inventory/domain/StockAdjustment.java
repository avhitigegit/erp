package com.erp.inventory.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "stock_adjustment", schema = "inventory",
        indexes = {
            @Index(name = "idx_stock_adj_company", columnList = "company_id"),
            @Index(name = "idx_stock_adj_store",   columnList = "store_id"),
            @Index(name = "idx_stock_adj_status",  columnList = "status")
        })
@Getter
@Setter
public class StockAdjustment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "adjustment_number", nullable = false, length = 50)
    private String adjustmentNumber;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "adjustment_date", nullable = false)
    private LocalDate adjustmentDate;

    @Column(name = "reason_code", nullable = false, length = 30)
    private String reasonCode;

    @Column(name = "reason_detail")
    private String reasonDetail;

    @Column(nullable = false, length = 30)
    private String status = "pending_approval";

    @Column(name = "approval_instance_id")
    private UUID approvalInstanceId;

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "adjustment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    private List<StockAdjustmentLine> lines = new ArrayList<>();
}
