package com.erp.procurement.domain;

import com.erp.platform.api.AuditEntityListener;
import com.erp.platform.api.Audited;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Audited
@Entity
@EntityListeners(AuditEntityListener.class)
@Table(name = "purchase_order", schema = "procurement",
        indexes = {
            @Index(name = "idx_po_company",  columnList = "company_id"),
            @Index(name = "idx_po_supplier", columnList = "supplier_id"),
            @Index(name = "idx_po_status",   columnList = "status")
        })
@Getter
@Setter
public class PurchaseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "po_number", nullable = false, length = 50)
    private String poNumber;

    @Column(name = "supplier_id", nullable = false)
    private UUID supplierId;

    @Column(name = "requisition_id")
    private UUID requisitionId;

    @Column(name = "quotation_id")
    private UUID quotationId;

    @Column(name = "payment_type", nullable = false, length = 20)
    private String paymentType;

    @Column(name = "credit_days")
    private Integer creditDays;

    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @Column(name = "expected_delivery_date")
    private LocalDate expectedDeliveryDate;

    @Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "is_direct_purchase", nullable = false)
    private boolean directPurchase = false;

    @Column(nullable = false, length = 30)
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

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    private List<PurchaseOrderLine> lines = new ArrayList<>();
}
