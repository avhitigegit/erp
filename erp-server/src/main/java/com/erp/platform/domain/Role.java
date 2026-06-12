package com.erp.platform.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.util.UUID;

@Entity
@Table(name = "role", schema = "platform",
        indexes = @Index(name = "idx_role_company", columnList = "company_id"))
@SQLRestriction("deleted = false")
@Getter
@Setter
public class Role extends BaseEntity {

    @Column(name = "company_id")
    private UUID companyId;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false)
    private boolean deleted = false;
}
