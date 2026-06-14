package com.erp.finance.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "journal_line", schema = "finance",
        indexes = {
            @Index(name = "idx_journal_line_entry",   columnList = "entry_id"),
            @Index(name = "idx_journal_line_account", columnList = "account_id")
        })
@Getter
@Setter
public class JournalLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entry_id", nullable = false)
    private JournalEntry entry;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal debit = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal credit = BigDecimal.ZERO;

    @Column(name = "project_site_id")
    private UUID projectSiteId;

    @Column(name = "supplier_id")
    private UUID supplierId;

    @Column(name = "employee_id")
    private UUID employeeId;

    @Column(length = 500)
    private String description;

    @Column(name = "line_number", nullable = false)
    private Integer lineNumber;
}
