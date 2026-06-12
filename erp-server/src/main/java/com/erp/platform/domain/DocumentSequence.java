package com.erp.platform.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "document_sequence", schema = "platform",
        indexes = @Index(name = "idx_doc_sequence_company", columnList = "company_id"))
@Getter
@Setter
public class DocumentSequence {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id")
    private UUID companyId;

    @Column(name = "doc_type", nullable = false)
    private String docType;

    @Column(nullable = false)
    private String prefix;

    @Column(name = "next_number", nullable = false)
    private Integer nextNumber;

    @Column(name = "year_reset", nullable = false)
    private boolean yearReset;

    @Column(name = "current_year")
    private Integer currentYear;
}
