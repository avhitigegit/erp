package com.erp.procurement.domain;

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
@Table(name = "quotation", schema = "procurement",
        indexes = {
            @Index(name = "idx_quotation_company",     columnList = "company_id"),
            @Index(name = "idx_quotation_requisition", columnList = "requisition_id"),
            @Index(name = "idx_quotation_supplier",    columnList = "supplier_id")
        })
@Getter
@Setter
public class Quotation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requisition_id", nullable = false)
    private PurchaseRequisition requisition;

    @Column(name = "supplier_id", nullable = false)
    private UUID supplierId;

    @Column(name = "quote_date", nullable = false)
    private LocalDate quoteDate;

    @Column(name = "validity_date")
    private LocalDate validityDate;

    @Column(name = "payment_terms", nullable = false, length = 20)
    private String paymentTerms;

    @Column(name = "credit_days")
    private Integer creditDays;

    private String notes;

    @Column(length = 20)
    private String status = "active";

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "quotation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<QuotationLine> lines = new ArrayList<>();
}
