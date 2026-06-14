package com.erp.inventory.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "grn", schema = "inventory",
        indexes = {
            @Index(name = "idx_grn_company",  columnList = "company_id"),
            @Index(name = "idx_grn_po",       columnList = "po_id"),
            @Index(name = "idx_grn_supplier", columnList = "supplier_id"),
            @Index(name = "idx_grn_store",    columnList = "store_id"),
            @Index(name = "idx_grn_status",   columnList = "status")
        })
@Getter
@Setter
public class Grn {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "grn_number", nullable = false, length = 50)
    private String grnNumber;

    @Column(name = "po_id")
    private UUID poId;

    @Column(name = "supplier_id", nullable = false)
    private UUID supplierId;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "received_date", nullable = false)
    private LocalDate receivedDate;

    @Column(name = "received_by", nullable = false)
    private UUID receivedBy;

    @Column(name = "payment_type", nullable = false, length = 20)
    private String paymentType = "cash";

    @Column(nullable = false, length = 20)
    private String status = "draft";

    private String notes;

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    @OneToMany(mappedBy = "grn", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    private List<GrnLine> lines = new ArrayList<>();
}
