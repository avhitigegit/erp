package com.erp.finance.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "budget", schema = "finance",
        indexes = @Index(name = "idx_budget_company_year", columnList = "company_id, year"))
@Getter
@Setter
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(nullable = false)
    private Integer year;

    @Column(name = "category_id")
    private UUID categoryId;

    @Column(name = "project_site_id")
    private UUID projectSiteId;

    @Column(length = 500)
    private String notes;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "budget_id")
    @OrderBy("month ASC")
    private List<BudgetLine> lines = new ArrayList<>();
}
