package com.erp.finance.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "journal_entry", schema = "finance",
        indexes = {
            @Index(name = "idx_journal_entry_company", columnList = "company_id"),
            @Index(name = "idx_journal_entry_period",  columnList = "period_id"),
            @Index(name = "idx_journal_entry_source",  columnList = "source_id")
        })
@Getter
@Setter
public class JournalEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "entry_number", nullable = false, length = 50)
    private String entryNumber;

    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    @Column(name = "source_type", nullable = false, length = 30)
    private String sourceType;

    @Column(name = "source_id", nullable = false)
    private UUID sourceId;

    @Column(nullable = false)
    private String description;

    @Column(name = "period_id", nullable = false)
    private UUID periodId;

    @Column(name = "posted_by")
    private UUID postedBy;

    @Column(name = "posted_at", nullable = false)
    private Instant postedAt;

    @Column(name = "is_reversed", nullable = false)
    private boolean reversed = false;

    @Column(name = "reversal_of")
    private UUID reversalOf;

    @OneToMany(mappedBy = "entry", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    private List<JournalLine> lines = new ArrayList<>();
}
