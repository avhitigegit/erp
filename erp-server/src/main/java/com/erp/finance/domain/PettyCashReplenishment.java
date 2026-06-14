package com.erp.finance.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "petty_cash_replenishment", schema = "finance",
        indexes = {
            @Index(name = "idx_pcr_float",   columnList = "float_id"),
            @Index(name = "idx_pcr_company", columnList = "company_id")
        })
@Getter
@Setter
public class PettyCashReplenishment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "float_id", nullable = false)
    private UUID floatId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt = Instant.now();

    @Column(name = "paid_from", length = 20)
    private String paidFrom;

    @Column(name = "bank_account_id")
    private UUID bankAccountId;

    @Column(nullable = false, length = 20)
    private String status = "pending";

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "completed_by")
    private UUID completedBy;
}
