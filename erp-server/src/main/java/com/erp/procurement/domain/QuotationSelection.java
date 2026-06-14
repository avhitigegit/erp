package com.erp.procurement.domain;

import com.erp.platform.api.AuditEntityListener;
import com.erp.platform.api.Audited;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Audited
@Entity
@EntityListeners(AuditEntityListener.class)
@Table(name = "quotation_selection", schema = "procurement",
        indexes = @Index(name = "idx_quotation_selection_requisition", columnList = "requisition_id"))
@Getter
@Setter
public class QuotationSelection {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "requisition_id", nullable = false)
    private UUID requisitionId;

    @Column(name = "selected_quotation_id", nullable = false)
    private UUID selectedQuotationId;

    @Column(name = "is_lowest_price", nullable = false)
    private boolean lowestPrice;

    private String justification;

    @Column(name = "selected_by", nullable = false)
    private UUID selectedBy;

    @Column(name = "selected_at", nullable = false)
    private Instant selectedAt;
}
