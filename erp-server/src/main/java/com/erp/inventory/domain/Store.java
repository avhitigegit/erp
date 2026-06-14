package com.erp.inventory.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "store", schema = "inventory",
        indexes = {
            @Index(name = "idx_store_company", columnList = "company_id"),
            @Index(name = "idx_store_site",    columnList = "project_site_id")
        })
@Getter
@Setter
public class Store {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(nullable = false, length = 50)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 20)
    private String type;

    @Column(name = "project_site_id")
    private UUID projectSiteId;

    private String address;

    @Column(nullable = false, length = 20)
    private String status = "active";
}
