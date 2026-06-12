package com.erp.platform.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.util.UUID;

@Entity
@Table(name = "app_user", schema = "platform",
        indexes = @Index(name = "idx_app_user_company", columnList = "company_id"))
@SQLRestriction("deleted = false")
@Getter
@Setter
public class AppUser extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(nullable = false)
    private String username;

    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String status;

    @Column(name = "employee_id")
    private UUID employeeId;

    @Column(nullable = false)
    private boolean deleted = false;
}
