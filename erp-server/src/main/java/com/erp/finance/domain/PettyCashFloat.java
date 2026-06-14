package com.erp.finance.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "petty_cash_float", schema = "finance",
        indexes = @Index(name = "idx_pcf_company", columnList = "company_id"))
@Getter
@Setter
public class PettyCashFloat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "custodian_user_id", nullable = false)
    private UUID custodianUserId;

    @Column(name = "custodian_name", nullable = false, length = 200)
    private String custodianName;

    @Column(name = "float_limit", nullable = false)
    private BigDecimal floatLimit;

    @Column(name = "current_balance", nullable = false)
    private BigDecimal currentBalance = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String status = "active";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
