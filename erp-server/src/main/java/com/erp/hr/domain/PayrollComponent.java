package com.erp.hr.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "payroll_component", schema = "hr")
@Getter
@Setter
public class PayrollComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "component_type", nullable = false, length = 20)
    private String componentType;

    @Column(name = "formula_type", nullable = false, length = 30)
    private String formulaType;

    @Column(name = "is_taxable", nullable = false)
    private boolean taxable = false;

    @Column(name = "is_system", nullable = false)
    private boolean system = false;

    @Column(nullable = false, length = 20)
    private String status = "active";
}
