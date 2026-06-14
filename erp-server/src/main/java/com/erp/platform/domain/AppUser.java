package com.erp.platform.domain;

import com.erp.platform.api.AuditEntityListener;
import com.erp.platform.api.Audited;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.util.UUID;

@Audited
@Entity
@EntityListeners(AuditEntityListener.class)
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

    @JsonIgnore
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String status;

    @Column(name = "employee_id")
    private UUID employeeId;

    @Column(nullable = false)
    private boolean deleted = false;
}
