package com.erp.finance.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "payment_allocation", schema = "finance",
        indexes = {
            @Index(name = "idx_pa_payment", columnList = "payment_id"),
            @Index(name = "idx_pa_payable", columnList = "payable_id")
        })
@Getter
@Setter
public class PaymentAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(name = "payable_id", nullable = false)
    private UUID payableId;

    @Column(name = "allocated_amount", nullable = false)
    private BigDecimal allocatedAmount;
}
