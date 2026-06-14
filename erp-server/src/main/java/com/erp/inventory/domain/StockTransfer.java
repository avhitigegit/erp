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
@Table(name = "stock_transfer", schema = "inventory",
        indexes = {
            @Index(name = "idx_stock_transfer_company",    columnList = "company_id"),
            @Index(name = "idx_stock_transfer_from_store", columnList = "from_store_id"),
            @Index(name = "idx_stock_transfer_to_store",   columnList = "to_store_id"),
            @Index(name = "idx_stock_transfer_status",     columnList = "status")
        })
@Getter
@Setter
public class StockTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "transfer_number", nullable = false, length = 50)
    private String transferNumber;

    @Column(name = "from_store_id", nullable = false)
    private UUID fromStoreId;

    @Column(name = "to_store_id", nullable = false)
    private UUID toStoreId;

    @Column(name = "transfer_date", nullable = false)
    private LocalDate transferDate;

    @Column(nullable = false, length = 20)
    private String status = "draft";

    private String notes;

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "transfer", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    private List<StockTransferLine> lines = new ArrayList<>();
}
