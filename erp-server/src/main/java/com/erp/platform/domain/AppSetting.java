package com.erp.platform.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "app_setting", schema = "platform",
        indexes = @Index(name = "idx_app_setting_company", columnList = "company_id"))
@Getter
@Setter
public class AppSetting {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id")
    private UUID companyId;

    @Column(name = "key", nullable = false)
    private String key;

    private String value;

    @Column(name = "value_type", nullable = false)
    private String valueType;

    private String description;
}
