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
@Table(name = "issue_note", schema = "inventory",
        indexes = {
            @Index(name = "idx_issue_note_company", columnList = "company_id"),
            @Index(name = "idx_issue_note_store",   columnList = "store_id"),
            @Index(name = "idx_issue_note_status",  columnList = "status")
        })
@Getter
@Setter
public class IssueNote {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "issue_number", nullable = false, length = 50)
    private String issueNumber;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "issued_to_type", nullable = false, length = 20)
    private String issuedToType;

    @Column(name = "issued_to_id")
    private UUID issuedToId;

    @Column(name = "issued_to_label", nullable = false)
    private String issuedToLabel;

    @Column(nullable = false)
    private String purpose;

    @Column(name = "issued_date", nullable = false)
    private LocalDate issuedDate;

    @Column(nullable = false, length = 20)
    private String status = "draft";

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

    @OneToMany(mappedBy = "issueNote", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    private List<IssueNoteLine> lines = new ArrayList<>();
}
