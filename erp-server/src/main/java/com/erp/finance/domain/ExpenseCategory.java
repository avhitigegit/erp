package com.erp.finance.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "expense_category", schema = "finance",
        indexes = @Index(name = "idx_expense_category_company", columnList = "company_id"))
@Getter
@Setter
public class ExpenseCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(nullable = false)
    private String name;

    @Column(name = "default_account_id")
    private UUID defaultAccountId;

    @Column(nullable = false, length = 20)
    private String status = "active";
}
